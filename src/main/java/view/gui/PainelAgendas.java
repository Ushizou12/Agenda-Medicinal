package view.gui;

import dto.AgendaDTO;
import dto.RemedioDTO;
import dto.TarefaDTO;
import exception.RegraException;
import facade.AgendaFacade;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import view.AgendaView;

/**
 * Aba de agendas: tabela de agendas (por data) e, embaixo, as tarefas da
 * agenda selecionada.
 */
public class PainelAgendas extends PainelBase {

    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Data", "Compromisso", "Descrição", "Status", "Remédios", "Tarefas"}, 0) {
        @Override
        public boolean isCellEditable(int linha, int coluna) {
            return false;
        }
    };
    private final JTable tabela = new JTable(modelo);
    private final DefaultListModel<TarefaDTO> modeloTarefas = new DefaultListModel<>();
    private final JList<TarefaDTO> listaTarefas = new JList<>(modeloTarefas);
    private List<AgendaDTO> agendas = List.of();

    public PainelAgendas(AgendaFacade facade, Supplier<String> usuarioAtual) {
        super(facade, usuarioAtual);

        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mostrarTarefas();
            }
        });
        listaTarefas.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listaTarefas.setCellRenderer(Formularios.renderer(TarefaDTO.class, AgendaView::resumoTarefa, ""));

        JScrollPane scrollTarefas = new JScrollPane(listaTarefas);
        scrollTarefas.setBorder(BorderFactory.createTitledBorder("Tarefas da agenda selecionada"));
        JSplitPane divisor = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(tabela), scrollTarefas);
        divisor.setResizeWeight(0.6);

        JPanel linhaAgenda = new JPanel(new FlowLayout(FlowLayout.LEFT));
        linhaAgenda.add(new JLabel("Agenda:"));
        linhaAgenda.add(botao("Nova...", this::novaAgenda));
        linhaAgenda.add(botao("Editar...", this::editarAgenda));
        linhaAgenda.add(botao("Concluir / reabrir", this::alternarConclusao));
        linhaAgenda.add(botao("Remover", this::removerAgenda));

        JPanel linhaTarefa = new JPanel(new FlowLayout(FlowLayout.LEFT));
        linhaTarefa.add(new JLabel("Tarefa:"));
        linhaTarefa.add(botao("Adicionar...", this::adicionarTarefa));
        linhaTarefa.add(botao("Editar...", this::editarTarefa));
        linhaTarefa.add(botao("Remover", this::removerTarefa));

        JPanel botoes = new JPanel(new GridLayout(2, 1));
        botoes.add(linhaAgenda);
        botoes.add(linhaTarefa);

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        add(divisor, BorderLayout.CENTER);
        add(botoes, BorderLayout.SOUTH);
    }

    @Override
    public void atualizar() {
        Long selecionadaId = (tabela.getSelectedRow() >= 0 && tabela.getSelectedRow() < agendas.size())
                ? agendas.get(tabela.getSelectedRow()).id() : null;

        String u = usuarioOuNull();
        agendas = (u == null) ? List.of() : facade.listarAgendas(u);

        modelo.setRowCount(0);
        for (AgendaDTO a : agendas) {
            modelo.addRow(new Object[]{
                a.data().format(Formularios.DATA_HORA), a.nome(), a.descricao(),
                a.concluida() ? "Concluída" : "Pendente",
                a.remedios().isEmpty() ? "—"
                        : a.remedios().stream().map(RemedioDTO::nome).collect(Collectors.joining(", ")),
                a.tarefas().size()});
        }
        // mantem a mesma agenda selecionada depois de recarregar
        for (int i = 0; i < agendas.size(); i++) {
            if (agendas.get(i).id() != null && agendas.get(i).id().equals(selecionadaId)) {
                tabela.setRowSelectionInterval(i, i);
                break;
            }
        }
        mostrarTarefas();
    }

    private void mostrarTarefas() {
        modeloTarefas.clear();
        int linha = tabela.getSelectedRow();
        if (linha >= 0 && linha < agendas.size()) {
            agendas.get(linha).tarefas().forEach(modeloTarefas::addElement);
        }
    }

    private AgendaDTO agendaSelecionada() {
        int linha = tabela.getSelectedRow();
        if (linha < 0 || linha >= agendas.size()) {
            throw new RegraException("Selecione uma agenda na tabela.");
        }
        return agendas.get(linha);
    }

    // ---------------------------------------------------------------- acoes
    /** Cria uma agenda nova ja com a primeira tarefa (mesmo fluxo da opcao 4 do console). */
    private void novaAgenda() {
        String u = usuario();
        if (Formularios.novaAgenda(this, facade.listarRemedios(u), dto -> facade.criarAgenda(u, dto))) {
            atualizar();
        }
    }

    private void adicionarTarefa() {
        AgendaDTO agenda = agendaSelecionada();
        if (Formularios.tarefa(this, null, dto -> facade.adicionarTarefa(agenda.id(), dto))) {
            atualizar();
        }
    }

    /** Edita titulo, descricao, situacao e remedios (zero, um ou varios) da agenda selecionada. */
    private void editarAgenda() {
        String u = usuario();
        AgendaDTO a = agendaSelecionada();
        if (Formularios.editarAgenda(this, a, facade.listarRemedios(u), dados -> {
            facade.atualizarAgenda(a.id(), dados.nome(), dados.descricao(), dados.concluida());
            facade.definirRemediosDaAgenda(u, a.id(), dados.remedios().stream().map(RemedioDTO::id).toList());
        })) {
            atualizar();
        }
    }

    /** Edita a tarefa selecionada na lista de baixo (ela continua na mesma agenda). */
    private void editarTarefa() {
        agendaSelecionada();
        TarefaDTO atual = listaTarefas.getSelectedValue();
        if (atual == null) {
            throw new RegraException("Selecione uma tarefa na lista de baixo.");
        }
        if (Formularios.tarefa(this, atual, dto -> {
            if (!facade.atualizarTarefa(atual.id(), dto)) {
                throw new RegraException("Não foi possível atualizar a tarefa.");
            }
        })) {
            atualizar();
        }
    }

    private void alternarConclusao() {
        AgendaDTO a = agendaSelecionada();
        facade.atualizarAgenda(a.id(), a.nome(), a.descricao(), !a.concluida());
        atualizar();
    }

    private void removerTarefa() {
        AgendaDTO agenda = agendaSelecionada();
        TarefaDTO tarefa = listaTarefas.getSelectedValue();
        if (tarefa == null) {
            throw new RegraException("Selecione uma tarefa na lista de baixo.");
        }
        if (!Formularios.perguntar(this, "Remover a tarefa '" + tarefa.nome() + "'?")) {
            return;
        }
        facade.removerTarefa(agenda.id(), tarefa.id());
        atualizar();
    }

    private void removerAgenda() {
        AgendaDTO agenda = agendaSelecionada();
        if (!Formularios.perguntar(this, "Remover a agenda '" + agenda.nome() + "' e todas as suas tarefas?")) {
            return;
        }
        facade.removerAgenda(agenda.id());
        atualizar();
    }
}
