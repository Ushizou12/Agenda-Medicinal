/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package view.gui;

import dto.AgendaDTO;
import dto.RemedioDTO;
import dto.TarefaDTO;
import exception.RegraException;
import facade.AgendaFacade;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import view.AgendaView;

/**
 *
 * @author mathe
 */

/**
 * Aba de agendas: tabela de agendas (por data) e, embaixo, as tarefas da
 * agenda selecionada.
 */
public class PainelAgendas extends PainelBase {

    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Data", "Compromisso", "Descrição", "Status", "Remédio", "Tarefas"}, 0) {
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

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.LEFT));
        botoes.add(botao("Nova agenda...", this::novaAgenda));
        botoes.add(botao("Adicionar tarefa...", this::adicionarTarefa));
        botoes.add(botao("Concluir / reabrir", this::alternarConclusao));
        botoes.add(botao("Remover tarefa", this::removerTarefa));
        botoes.add(botao("Remover agenda", this::removerAgenda));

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
                a.remedio() != null ? a.remedio().nome() : "—",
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
        List<RemedioDTO> remedios = facade.listarRemedios(u);

        JTextField titulo = new JTextField();
        JTextField descricao = new JTextField();
        JCheckBox concluida = new JCheckBox("Concluída");
        JComboBox<RemedioDTO> cbRemedio = new JComboBox<>();
        cbRemedio.addItem(null);                       // null = sem remedio
        remedios.forEach(cbRemedio::addItem);
        cbRemedio.setRenderer(Formularios.renderer(RemedioDTO.class, RemedioDTO::nome, "(nenhum)"));

        var form = Formularios.painel(
                "Título da agenda:", titulo,
                "Descrição:", descricao,
                "Remédio (opcional):", cbRemedio,
                "", concluida);
        if (!Formularios.confirmar(this, "Nova agenda", form)) {
            return;
        }
        TarefaDTO tarefa = Formularios.pedirTarefa(this);
        if (tarefa == null) {
            return;
        }
        AgendaDTO dto = new AgendaDTO(null, tarefa.dataLimite(), titulo.getText().trim(),
                descricao.getText().trim(), concluida.isSelected(),
                (RemedioDTO) cbRemedio.getSelectedItem(), null, List.of(tarefa));
        facade.criarAgenda(u, dto);
        atualizar();
    }

    private void adicionarTarefa() {
        AgendaDTO agenda = agendaSelecionada();
        TarefaDTO tarefa = Formularios.pedirTarefa(this);
        if (tarefa == null) {
            return;
        }
        facade.adicionarTarefa(agenda.id(), tarefa);
        atualizar();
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
