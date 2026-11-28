/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package view.gui;

import dto.TarefaDTO;
import facade.AgendaFacade;
import java.awt.BorderLayout;
import java.awt.Font;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import model.Categoria;

/**
 *
 * @author mathe
 */

/** Aba de relatorios (equivalente grafico da opcao 13 do console). */
public class PainelRelatorios extends PainelBase {

    private final JTextArea texto = new JTextArea();

    public PainelRelatorios(AgendaFacade facade, Supplier<String> usuarioAtual) {
        super(facade, usuarioAtual);
        texto.setEditable(false);
        texto.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        add(new JScrollPane(texto), BorderLayout.CENTER);
    }

    @Override
    public void atualizar() {
        StringBuilder sb = new StringBuilder();

        sb.append("TAREFAS POR CATEGORIA\n");
        Map<Categoria, Long> porCategoria = facade.tarefasPorCategoria();
        if (porCategoria.isEmpty()) {
            sb.append("  Nenhuma tarefa cadastrada.\n");
        } else {
            porCategoria.forEach((c, qtd) -> sb.append("  ").append(c.getUso())
                    .append(": ").append(qtd).append(" tarefa(s)\n"));
        }

        sb.append("\nTAREFAS POR PRAZO (as mais próximas primeiro)\n");
        List<TarefaDTO> porPrazo = facade.listarTarefasPorPrazo();
        if (porPrazo.isEmpty()) {
            sb.append("  Nenhuma tarefa cadastrada.\n");
        } else {
            porPrazo.forEach(t -> sb.append("  ").append(t.dataLimite().format(Formularios.DATA_HORA))
                    .append(" - ").append(t.nome())
                    .append(t.concluida() ? " (concluída)" : " (pendente)").append('\n'));
        }

        sb.append("\nPREVISÃO DE REPOSIÇÃO DE REMÉDIOS\n");
        String u = usuarioOuNull();
        if (u == null) {
            sb.append("  Selecione um usuário.\n");
        } else {
            sb.append("  ").append(facade.proximoARepor(u)
                    .map(r -> "Próximo remédio a repor: " + r)
                    .orElse("Este usuário não possui remédios cadastrados.")).append('\n');
        }

        texto.setText(sb.toString());
        texto.setCaretPosition(0);
    }
}