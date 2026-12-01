package view.gui;

import dto.CadastroDTO;
import exception.RegraException;
import facade.AgendaFacade;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.FlowLayout;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/** Aba de cadastro: mostra os dados do usuario escolhido e permite criar/remover. */
public class PainelCadastro extends PainelBase {

    private final JTextArea texto = new JTextArea();
    private final Consumer<String> aoMudarUsuarios;

    /**
     * @param aoMudarUsuarios chamado quando a lista de usuarios muda; recebe o
     * nome a selecionar (ou {@code null} para manter a selecao)
     */
    public PainelCadastro(AgendaFacade facade, Supplier<String> usuarioAtual, Consumer<String> aoMudarUsuarios) {
        super(facade, usuarioAtual);
        this.aoMudarUsuarios = aoMudarUsuarios;

        texto.setEditable(false);
        texto.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.LEFT));
        botoes.add(botao("Novo cadastro...", this::novo));
        botoes.add(botao("Editar cadastro...", this::editar));
        botoes.add(botao("Remover cadastro", this::remover));
        botoes.add(botao("Ver todos os cadastros", this::verTodos));

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        add(new JScrollPane(texto), BorderLayout.CENTER);
        add(botoes, BorderLayout.SOUTH);
    }

    @Override
    public void atualizar() {
        String u = usuarioOuNull();
        if (u == null) {
            texto.setText("Nenhum usuário cadastrado. Clique em \"Novo cadastro...\".");
            return;
        }
        texto.setText(facade.relatorioCadastro(u).orElse("Usuário não encontrado."));
        texto.setCaretPosition(0);
    }

    private void novo() {
        String[] criado = new String[1];
        if (Formularios.cadastro(this, null, dto -> {
            facade.cadastrar(dto);
            criado[0] = dto.nomeUsuario();
        })) {
            Formularios.info(this, "Cadastro realizado com sucesso!");
            aoMudarUsuarios.accept(criado[0]);
        }
    }

    private void editar() {
        String u = usuario();
        CadastroDTO atual = facade.buscarPorUsuario(u)
                .orElseThrow(() -> new RegraException("Usuário não encontrado."));
        String[] novoNome = new String[1];
        if (Formularios.cadastro(this, atual, dto -> {
            facade.atualizarCadastro(u, dto);
            novoNome[0] = dto.nomeUsuario();
        })) {
            Formularios.info(this, "Cadastro atualizado com sucesso!");
            aoMudarUsuarios.accept(novoNome[0]);   // o nome pode ter mudado
        }
    }

    private void verTodos() {
        List<String> todos = facade.relatorioCadastros();
        Formularios.mostrarTexto(this, "Todos os cadastros",
                todos.isEmpty() ? "Nenhum cadastro." : String.join("\n", todos));
    }

    private void remover() {
        String u = usuario();
        if (!Formularios.perguntar(this, "Remover o cadastro de '" + u + "' e todas as suas agendas?")) {
            return;
        }
        facade.removerCadastro(u);
        aoMudarUsuarios.accept(null);
    }
}
