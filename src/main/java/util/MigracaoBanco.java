package util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Ajusta bancos H2 criados por versoes antigas do projeto.
 *
 * <p>Antigamente a {@code Agenda} apontava para UMA tarefa
 * ({@code agenda.tarefa_id}) e a {@code Tarefa} nao tinha dono. Hoje a
 * {@code Tarefa} tem a coluna obrigatoria {@code agenda_id}. O
 * {@code hbm2ddl=update} do Hibernate nao consegue criar uma coluna
 * {@code NOT NULL} numa tabela que ja tem linhas (o H2 recusa e o Hibernate so
 * emite um aviso), entao a coluna nunca aparecia e qualquer consulta a
 * {@code Tarefa} falhava com "Column AGENDA_ID not found".</p>
 *
 * <p>Esta classe corrige isso sem apagar o banco: faz um backup completo
 * antes e so remove as tarefas antigas, que nao pertencem a nenhuma agenda no
 * modelo atual. Se algo falhar, apenas registra o erro e o programa continua.</p>
 */
final class MigracaoBanco {

    private MigracaoBanco() {
    }

    /** Roda ANTES de o Hibernate abrir o banco (e criar/alterar as tabelas). */
    static void antes(String url) {
        try (Connection c = DriverManager.getConnection(url, "sa", "")) {
            if (!existeTabela(c, "TAREFA") || existeColuna(c, "TAREFA", "AGENDA_ID")) {
                return;   // banco novo ou ja no esquema atual
            }
            String backup = "./data/backup-antes-da-migracao-" + System.currentTimeMillis() + ".sql";
            try (Statement st = c.createStatement()) {
                st.execute("SCRIPT TO '" + backup + "'");   // se falhar, nada e apagado
                if (existeColuna(c, "AGENDA", "TAREFA_ID")) {
                    try {
                        // a coluna antiga nao existe mais no modelo: se fosse NOT NULL, todo
                        // INSERT de agenda falharia
                        st.execute("ALTER TABLE AGENDA ALTER COLUMN TAREFA_ID SET NULL");
                    } catch (SQLException ignorada) {
                        // ja aceitava NULL
                    }
                    st.executeUpdate("UPDATE AGENDA SET TAREFA_ID = NULL");   // solta a chave antiga
                }
                int removidas = apagarTarefasAntigas(st);
                System.out.println("[Migracao] Esquema antigo detectado: " + removidas
                        + " tarefa(s) antiga(s) removida(s). Backup em " + backup);
            }
        } catch (SQLException e) {
            System.err.println("[Migracao] Nao foi possivel ajustar o banco: " + e.getMessage());
        }
    }

    /**
     * Roda DEPOIS de o Hibernate criar as tabelas novas: copia o remedio unico
     * antigo ({@code agenda.remedio_id}) para a tabela {@code agenda_remedios}.
     */
    static void depois(String url) {
        try (Connection c = DriverManager.getConnection(url, "sa", "")) {
            if (!existeColuna(c, "AGENDA", "REMEDIO_ID") || !existeTabela(c, "AGENDA_REMEDIOS")) {
                return;
            }
            try (Statement st = c.createStatement()) {
                st.executeUpdate("INSERT INTO AGENDA_REMEDIOS (AGENDA_ID, REMEDIO_ID) "
                        + "SELECT a.ID, a.REMEDIO_ID FROM AGENDA a WHERE a.REMEDIO_ID IS NOT NULL "
                        + "AND NOT EXISTS (SELECT 1 FROM AGENDA_REMEDIOS ar "
                        + "WHERE ar.AGENDA_ID = a.ID AND ar.REMEDIO_ID = a.REMEDIO_ID)");
                st.executeUpdate("UPDATE AGENDA SET REMEDIO_ID = NULL WHERE REMEDIO_ID IS NOT NULL");
            }
        } catch (SQLException e) {
            System.err.println("[Migracao] Nao foi possivel copiar os remedios das agendas: " + e.getMessage());
        }
    }

    /** Apaga as tarefas antigas; se alguma chave estrangeira antiga impedir, tenta de novo sem checa-la. */
    private static int apagarTarefasAntigas(Statement st) throws SQLException {
        try {
            return st.executeUpdate("DELETE FROM TAREFA");
        } catch (SQLException e) {
            st.execute("SET REFERENTIAL_INTEGRITY FALSE");
            try {
                return st.executeUpdate("DELETE FROM TAREFA");
            } finally {
                st.execute("SET REFERENTIAL_INTEGRITY TRUE");
            }
        }
    }

    private static boolean existeTabela(Connection c, String tabela) throws SQLException {
        String sql = "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES "
                + "WHERE TABLE_SCHEMA = 'PUBLIC' AND UPPER(TABLE_NAME) = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tabela);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private static boolean existeColuna(Connection c, String tabela, String coluna) throws SQLException {
        String sql = "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS "
                + "WHERE TABLE_SCHEMA = 'PUBLIC' AND UPPER(TABLE_NAME) = ? AND UPPER(COLUMN_NAME) = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tabela);
            ps.setString(2, coluna);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }
}
