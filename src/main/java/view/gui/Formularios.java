package view.gui;

import dto.AgendaDTO;
import dto.CadastroDTO;
import dto.RemedioDTO;
import dto.TarefaDTO;
import exception.RegraException;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FlowLayout;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import model.Categoria;

/**
 * Utilitarios e formularios da interface grafica. Cada formulario valida os
 * campos enquanto o usuario digita (ver {@link Campo} e {@link Dialogo}) e
 * recebe um {@code salvar}: a operacao que sera executada quando tudo estiver
 * certo. Se o {@code salvar} falhar, o aviso aparece no proprio formulario.
 */
public final class Formularios {

    /** Formatos usados para MOSTRAR datas (a leitura estrita fica em {@link Campo}). */
    public static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Formularios() {
    }

    // ---------------------------------------------------------------- erros
    /** Texto amigavel para uma falha (mesmas regras do {@code command.Menu}). */
    public static String mensagemDe(Throwable e) {
        if (e instanceof NumberFormatException) {
            return "Valor numérico inválido.";
        }
        if (e instanceof DateTimeException) {
            return "Data ou hora inválida. Use dd/MM/aaaa e dd/MM/aaaa HH:mm.";
        }
        if (e instanceof IllegalArgumentException || e instanceof RegraException) {
            return e.getMessage() != null ? e.getMessage() : "Dados inválidos.";
        }
        if (e instanceof ExceptionInInitializerError && e.getCause() != null) {
            return "Não foi possível abrir o banco de dados: " + e.getCause().getMessage();
        }
        if (e instanceof NoClassDefFoundError) {
            return "O banco de dados não pôde ser iniciado (veja o painel Output do NetBeans).";
        }
        e.printStackTrace();
        return "Erro inesperado: " + e.getMessage();
    }

    /** Executa a acao e mostra uma janela de aviso amigavel se algo falhar. */
    public static void executar(Component pai, Runnable acao) {
        try {
            acao.run();
        } catch (Exception | ExceptionInInitializerError | NoClassDefFoundError e) {
            erro(pai, mensagemDe(e));
        }
    }

    public static void erro(Component pai, String mensagem) {
        JOptionPane.showMessageDialog(pai, mensagem, "Atenção", JOptionPane.WARNING_MESSAGE);
    }

    public static void info(Component pai, String mensagem) {
        JOptionPane.showMessageDialog(pai, mensagem, "Agenda Medicinal", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean perguntar(Component pai, String mensagem) {
        return JOptionPane.showConfirmDialog(pai, mensagem, "Confirmação",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    /** Mostra um texto longo (somente leitura) numa janela com rolagem. */
    public static void mostrarTexto(Component pai, String titulo, String texto) {
        JTextArea area = new JTextArea(texto);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setCaretPosition(0);
        JScrollPane rolagem = new JScrollPane(area);
        rolagem.setPreferredSize(new Dimension(620, 420));
        JOptionPane.showMessageDialog(pai, rolagem, titulo, JOptionPane.PLAIN_MESSAGE);
    }

    // ---------------------------------------------------------- componentes
    /** Renderer para combos/listas: define como cada item aparece escrito. */
    public static <T> DefaultListCellRenderer renderer(Class<T> tipo, Function<T, String> texto, String quandoNulo) {
        return new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                    boolean selecionado, boolean foco) {
                super.getListCellRendererComponent(lista, valor, indice, selecionado, foco);
                if (valor == null) {
                    setText(quandoNulo);
                } else if (tipo.isInstance(valor)) {
                    setText(texto.apply(tipo.cast(valor)));
                }
                return this;
            }
        };
    }

    /**
     * Lista de caixas de marcar para escolher ZERO, UM OU VARIOS remedios.
     * Use {@link #selecionados()} depois que o dialogo for confirmado.
     */
    public static class SeletorRemedios extends JScrollPane {

        private final List<RemedioDTO> remedios;
        private final List<JCheckBox> caixas = new ArrayList<>();

        /**
         * @param remedios remedios que podem ser escolhidos
         * @param jaVinculados ids dos remedios que ja comecam marcados
         */
        public SeletorRemedios(List<RemedioDTO> remedios, List<Long> jaVinculados) {
            this.remedios = List.copyOf(remedios);
            JPanel lista = new JPanel();
            lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));
            for (RemedioDTO r : this.remedios) {
                JCheckBox caixa = new JCheckBox(r.nome(), jaVinculados.contains(r.id()));
                caixas.add(caixa);
                lista.add(caixa);
            }
            if (this.remedios.isEmpty()) {
                lista.add(new JLabel("Este usuário ainda não tem remédios."));
            }
            setViewportView(lista);
            setBorder(BorderFactory.createTitledBorder("Remédios (marque quantos quiser)"));
            setPreferredSize(new Dimension(380, 110));
        }

        public List<RemedioDTO> selecionados() {
            List<RemedioDTO> escolhidos = new ArrayList<>();
            for (int i = 0; i < caixas.size(); i++) {
                if (caixas.get(i).isSelected()) {
                    escolhidos.add(remedios.get(i));
                }
            }
            return escolhidos;
        }
    }

    // ------------------------------------------------------------- remedio
    /**
     * Formulario de remedio.
     *
     * @param base remedio a editar (campos preenchidos, id mantido) ou
     * {@code null} para um remedio novo
     * @param salvar operacao executada quando tudo estiver valido
     * @return {@code true} se o usuario confirmou e o {@code salvar} funcionou
     */
    public static boolean remedio(Component pai, RemedioDTO base, Consumer<RemedioDTO> salvar) {
        Campo nome = Campo.texto("Nome do remédio", base == null ? "" : base.nome(), true);
        Campo descricao = Campo.texto("Descrição (opcional)", base == null ? "" : base.descricao(), false);
        Campo qtd = Campo.inteiro("Quantidade de pílulas", base == null ? "" : String.valueOf(base.qtdPilulasAtual()),
                0, 100_000, "30");
        Campo inicio = Campo.data("Início da medicação (dd/mm/aaaa)",
                base == null ? LocalDate.now() : base.dataInicioMedicacao());
        Campo preco = Campo.decimal("Preço em R$", base == null ? "" : String.valueOf(base.preco()),
                0, false, 100_000, "10,50");
        Campo porDia = Campo.inteiro("Pílulas por dia", base == null ? "" : String.valueOf(base.pilulasPorDia()),
                1, 1_000, "2");

        return new Dialogo(pai, base == null ? "Novo remédio" : "Editar remédio")
                .campo(nome).campo(descricao).campo(qtd).campo(inicio).campo(preco).campo(porDia)
                .aoConfirmar(() -> salvar.accept(new RemedioDTO(base == null ? null : base.id(),
                        nome.texto(), descricao.texto(), qtd.inteiro(), inicio.data(),
                        preco.decimal(), porDia.inteiro())))
                .mostrar();
    }

    // -------------------------------------------------------------- tarefa
    /** Campos de uma tarefa (usados no formulario de tarefa e no de nova agenda). */
    private static final class CamposTarefa {

        final Campo titulo;
        final Campo descricao;
        final Campo prazo;
        final JComboBox<Categoria> categoria = new JComboBox<>(Categoria.values());
        final JSpinner prioridade;
        final JCheckBox concluida;

        CamposTarefa(TarefaDTO base) {
            titulo = Campo.texto("Título da tarefa", base == null ? "" : base.nome(), true);
            descricao = Campo.texto("Descrição (opcional)", base == null ? "" : base.descricao(), false);
            prazo = Campo.dataHora("Prazo (dd/mm/aaaa hh:mm)",
                    base == null ? LocalDateTime.now().plusDays(1).withSecond(0).withNano(0) : base.dataLimite());
            categoria.setRenderer(renderer(Categoria.class, Categoria::getUso, ""));
            if (base != null) {
                categoria.setSelectedItem(base.categoria());
            }
            prioridade = new JSpinner(new SpinnerNumberModel(
                    base == null ? 2 : Math.min(3, Math.max(1, base.prioridade())), 1, 3, 1));
            // so as setinhas mudam o valor: nao da para digitar algo invalido
            ((JSpinner.DefaultEditor) prioridade.getEditor()).getTextField().setEditable(false);
            concluida = new JCheckBox("Concluída", base != null && base.concluida());
        }

        void adicionarA(Dialogo d) {
            d.campo(titulo).campo(descricao).campo(prazo)
                    .linha("Categoria:", categoria)
                    .linha("Prioridade (1 a 3):", prioridade)
                    .linha("", concluida);
        }

        TarefaDTO montar(Long id) {
            return new TarefaDTO(id, titulo.texto(), descricao.texto(), prazo.dataHora(),
                    (Categoria) categoria.getSelectedItem(), (Integer) prioridade.getValue(),
                    concluida.isSelected());
        }
    }

    /**
     * Formulario de tarefa.
     *
     * @param base tarefa a editar (campos preenchidos, id mantido) ou
     * {@code null} para uma tarefa nova
     * @return {@code true} se o usuario confirmou e o {@code salvar} funcionou
     */
    public static boolean tarefa(Component pai, TarefaDTO base, Consumer<TarefaDTO> salvar) {
        CamposTarefa t = new CamposTarefa(base);
        Dialogo d = new Dialogo(pai, base == null ? "Nova tarefa" : "Editar tarefa");
        t.adicionarA(d);
        return d.aoConfirmar(() -> salvar.accept(t.montar(base == null ? null : base.id()))).mostrar();
    }

    // -------------------------------------------------------------- agenda
    /** Dados editaveis de uma agenda existente. */
    public record DadosAgenda(String nome, String descricao, boolean concluida, List<RemedioDTO> remedios) {
    }

    /**
     * Formulario de agenda nova, ja com a primeira tarefa (como a opcao 4 do
     * console). A data da agenda e o prazo dessa primeira tarefa.
     *
     * @param remediosDoUsuario remedios que podem ser vinculados
     */
    public static boolean novaAgenda(Component pai, List<RemedioDTO> remediosDoUsuario, Consumer<AgendaDTO> salvar) {
        Campo titulo = Campo.texto("Título da agenda", "", true);
        Campo descricao = Campo.texto("Descrição da agenda", "", true);   // o modelo exige descricao
        JCheckBox concluida = new JCheckBox("Agenda concluída");
        SeletorRemedios seletor = new SeletorRemedios(remediosDoUsuario, List.of());
        CamposTarefa t = new CamposTarefa(null);

        Dialogo d = new Dialogo(pai, "Nova agenda")
                .secao("Agenda")
                .campo(titulo).campo(descricao)
                .linha("", concluida)
                .componente(seletor)
                .secao("Primeira tarefa (o prazo dela será a data da agenda)");
        t.adicionarA(d);
        return d.aoConfirmar(() -> {
            TarefaDTO tarefa = t.montar(null);
            salvar.accept(new AgendaDTO(null, tarefa.dataLimite(), titulo.texto(), descricao.texto(),
                    concluida.isSelected(), seletor.selecionados(), null, List.of(tarefa)));
        }).mostrar();
    }

    /** Formulario para editar titulo, descricao, situacao e remedios de uma agenda. */
    public static boolean editarAgenda(Component pai, AgendaDTO atual, List<RemedioDTO> remediosDoUsuario,
            Consumer<DadosAgenda> salvar) {
        Campo titulo = Campo.texto("Título da agenda", atual.nome(), true);
        Campo descricao = Campo.texto("Descrição da agenda", atual.descricao(), true);
        JCheckBox concluida = new JCheckBox("Agenda concluída", atual.concluida());
        SeletorRemedios seletor = new SeletorRemedios(remediosDoUsuario,
                atual.remedios().stream().map(RemedioDTO::id).toList());

        return new Dialogo(pai, "Editar agenda")
                .campo(titulo).campo(descricao)
                .linha("", concluida)
                .componente(seletor)
                .aoConfirmar(() -> salvar.accept(new DadosAgenda(titulo.texto(), descricao.texto(),
                        concluida.isSelected(), seletor.selecionados())))
                .mostrar();
    }

    // ------------------------------------------------------------ cadastro
    /**
     * Formulario de cadastro. Para um cadastro novo ({@code base == null}) pede
     * tambem os remedios (ao menos um). Para editar, os remedios nao mudam aqui
     * (use a aba Remedios) e a senha precisa ser digitada de novo, porque so o
     * hash dela e guardado (igual ao console).
     *
     * @return {@code true} se o usuario confirmou e o {@code salvar} funcionou
     */
    public static boolean cadastro(Component pai, CadastroDTO base, Consumer<CadastroDTO> salvar) {
        boolean novo = (base == null);
        Campo usuario = Campo.texto("Nome do usuário", novo ? "" : base.nomeUsuario(), true);
        Campo email = Campo.email("E-mail", novo ? "" : base.email());
        Campo senha = Campo.senha(novo ? "Senha (mín. 6 caracteres)" : "Senha (digite de novo, mín. 6)");
        Campo pessoa = Campo.texto("Nome da pessoa", novo ? "" : base.nomePessoa(), true);
        Campo idade = Campo.inteiro("Idade (anos)", novo ? "" : String.valueOf(base.idade()), 0, 150, "30");
        Campo altura = Campo.decimal("Altura (em metros, ex: 1.75)", novo ? "" : String.valueOf(base.altura()),
                0, true, 3.0, "1.75");
        Campo peso = Campo.decimal("Peso (em kg, ex: 78.5)", novo ? "" : String.valueOf(base.peso()),
                0, true, 500, "78.5");

        Dialogo d = new Dialogo(pai, novo ? "Novo cadastro" : "Editar cadastro")
                .campo(usuario).campo(email).campo(senha).campo(pessoa).campo(idade).campo(altura).campo(peso);

        DefaultListModel<RemedioDTO> remedios = new DefaultListModel<>();
        if (novo) {
            d.componente(painelRemedios(remedios)).validarTambem(
                    () -> remedios.isEmpty() ? "Adicione pelo menos um remédio ao cadastro." : null);
        }
        return d.aoConfirmar(() -> salvar.accept(new CadastroDTO(usuario.texto(), email.texto(), senha.texto(),
                pessoa.texto(), idade.inteiro(), altura.decimal(), peso.decimal(),
                novo ? java.util.Collections.list(remedios.elements()) : base.remedios()))).mostrar();
    }

    /** Lista de remedios do cadastro novo, com botoes para adicionar e remover. */
    private static JPanel painelRemedios(DefaultListModel<RemedioDTO> modelo) {
        JList<RemedioDTO> lista = new JList<>(modelo);
        lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lista.setVisibleRowCount(3);
        lista.setCellRenderer(renderer(RemedioDTO.class,
                r -> r.nome() + " — " + r.qtdPilulasAtual() + " pílula(s), " + r.pilulasPorDia() + " por dia", ""));

        JPanel painel = new JPanel(new BorderLayout(6, 6));
        painel.setBorder(BorderFactory.createTitledBorder("Remédios (adicione pelo menos um)"));
        JScrollPane rolagem = new JScrollPane(lista);
        rolagem.setPreferredSize(new Dimension(380, 80));
        painel.add(rolagem, BorderLayout.CENTER);

        JButton adicionar = new JButton("Adicionar remédio...");
        adicionar.addActionListener(e -> executar(painel, () -> remedio(painel, null, modelo::addElement)));
        JButton remover = new JButton("Remover selecionado");
        remover.addActionListener(e -> {
            int i = lista.getSelectedIndex();
            if (i >= 0) {
                modelo.remove(i);
            }
        });
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        botoes.add(adicionar);
        botoes.add(remover);
        painel.add(botoes, BorderLayout.SOUTH);
        return painel;
    }
}
