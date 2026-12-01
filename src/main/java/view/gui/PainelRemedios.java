package view.gui;

import dto.RemedioDTO;
import exception.RegraException;
import facade.AgendaFacade;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/** Aba de remedios do usuario: lista, adiciona e remove. */
public class PainelRemedios extends PainelBase {

    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Nome", "Descrição", "Pílulas", "Início", "Preço (R$)", "Por dia"}, 0) {
        @Override
        public boolean isCellEditable(int linha, int coluna) {
            return false;
        }
    };
    private final JTable tabela = new JTable(modelo);
    private List<RemedioDTO> remedios = List.of();

    public PainelRemedios(AgendaFacade facade, Supplier<String> usuarioAtual) {
        super(facade, usuarioAtual);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.LEFT));
        botoes.add(botao("Adicionar remédio...", this::adicionar));
        botoes.add(botao("Editar selecionado...", this::editar));
        botoes.add(botao("Remover selecionado", this::remover));

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        add(new JScrollPane(tabela), BorderLayout.CENTER);
        add(botoes, BorderLayout.SOUTH);
    }

    @Override
    public void atualizar() {
        modelo.setRowCount(0);
        String u = usuarioOuNull();
        remedios = (u == null) ? List.of() : facade.listarRemedios(u);
        for (RemedioDTO r : remedios) {
            modelo.addRow(new Object[]{r.nome(), r.descricao(), r.qtdPilulasAtual(),
                r.dataInicioMedicacao().format(Formularios.DATA),
                String.format("%.2f", r.preco()), r.pilulasPorDia()});
        }
    }

    private void adicionar() {
        String u = usuario();
        if (Formularios.remedio(this, null, dto -> facade.adicionarRemedio(u, dto))) {
            atualizar();
        }
    }

    private void editar() {
        String u = usuario();
        int linha = tabela.getSelectedRow();
        if (linha < 0 || linha >= remedios.size()) {
            throw new RegraException("Selecione um remédio na tabela.");
        }
        // a ordem da tabela = ordem da lista da facade
        if (Formularios.remedio(this, remedios.get(linha), dto -> facade.atualizarRemedio(u, linha, dto))) {
            atualizar();
        }
    }

    private void remover() {
        String u = usuario();
        int linha = tabela.getSelectedRow();
        if (linha < 0) {
            throw new RegraException("Selecione um remédio na tabela.");
        }
        String nome = (String) modelo.getValueAt(linha, 0);
        if (!Formularios.perguntar(this, "Remover o remédio '" + nome + "'?\n"
                + "(as agendas ligadas a ele continuam, só perdem o vínculo)")) {
            return;
        }
        facade.removerRemedio(u, linha);   // a ordem da tabela = ordem da lista da facade
        atualizar();
    }
}
