/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package view.gui;

import dto.RemedioDTO;
import exception.RegraException;
import facade.AgendaFacade;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/**
 *
 * @author mathe
 */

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

    public PainelRemedios(AgendaFacade facade, Supplier<String> usuarioAtual) {
        super(facade, usuarioAtual);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.LEFT));
        botoes.add(botao("Adicionar remédio...", this::adicionar));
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
        if (u == null) {
            return;
        }
        for (RemedioDTO r : facade.listarRemedios(u)) {
            modelo.addRow(new Object[]{r.nome(), r.descricao(), r.qtdPilulasAtual(),
                r.dataInicioMedicacao().format(Formularios.DATA),
                String.format("%.2f", r.preco()), r.pilulasPorDia()});
        }
    }

    private void adicionar() {
        String u = usuario();
        RemedioDTO novo = Formularios.pedirRemedio(this);
        if (novo == null) {
            return;
        }
        facade.adicionarRemedio(u, novo);
        atualizar();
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