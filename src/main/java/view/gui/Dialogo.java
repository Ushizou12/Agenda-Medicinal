package view.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;

/**
 * Formulario modal com validacao: o botao OK so fecha a janela quando todos os
 * {@link Campo}s estao validos E a operacao ({@link #aoConfirmar}) funcionou.
 * Se algo falhar (campo errado, ou uma regra da facade como "usuario ja
 * existe"), o aviso aparece DENTRO do formulario e tudo o que foi digitado e
 * mantido.
 */
public final class Dialogo {

    private static final Color VERMELHO = new Color(190, 30, 30);

    private final Component pai;
    private final String titulo;
    private final JPanel form = new JPanel(new GridBagLayout());
    private final List<Campo> campos = new ArrayList<>();
    private final JLabel mensagem = new JLabel(" ");
    private Supplier<String> validacaoExtra = () -> null;
    private Runnable aoConfirmar = () -> { };
    private JDialog dialogo;
    private boolean salvo;
    private int linha;

    public Dialogo(Component pai, String titulo) {
        this.pai = pai;
        this.titulo = titulo;
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 4, 12));
    }

    /** Titulo de uma parte do formulario (ex.: "Primeira tarefa"). */
    public Dialogo secao(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(l.getFont().deriveFont(Font.BOLD));
        GridBagConstraints c = restricoes(0, linha++, 2);
        c.insets = new Insets(linha == 1 ? 0 : 12, 0, 4, 0);
        form.add(l, c);
        return this;
    }

    /** Campo de texto validado, com a mensagem de erro logo abaixo. */
    public Dialogo campo(Campo campo) {
        campos.add(campo);
        GridBagConstraints rot = restricoes(0, linha, 1);
        rot.insets = new Insets(4, 0, 0, 10);
        form.add(campo.rotuloLabel(), rot);

        GridBagConstraints ent = restricoes(1, linha, 1);
        ent.weightx = 1;
        ent.fill = GridBagConstraints.HORIZONTAL;
        ent.insets = new Insets(4, 0, 0, 0);
        form.add(campo.entrada(), ent);

        GridBagConstraints err = restricoes(1, linha + 1, 1);
        err.weightx = 1;
        err.fill = GridBagConstraints.HORIZONTAL;
        form.add(campo.erroLabel(), err);
        linha += 2;
        return this;
    }

    /** Linha com rotulo + componente que nao precisa de validacao (combo, caixa de marcar...). */
    public Dialogo linha(String rotulo, JComponent componente) {
        GridBagConstraints rot = restricoes(0, linha, 1);
        rot.insets = new Insets(4, 0, 4, 10);
        form.add(new JLabel(rotulo), rot);

        GridBagConstraints comp = restricoes(1, linha, 1);
        comp.weightx = 1;
        comp.fill = GridBagConstraints.HORIZONTAL;
        comp.insets = new Insets(4, 0, 4, 0);
        form.add(componente, comp);
        linha++;
        return this;
    }

    /** Componente que ocupa a largura toda (ex.: lista de remedios). */
    public Dialogo componente(JComponent componente) {
        GridBagConstraints c = restricoes(0, linha++, 2);
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(6, 0, 6, 0);
        form.add(componente, c);
        return this;
    }

    /** Validacao extra, feita ao clicar em OK (devolve a mensagem de erro ou {@code null}). */
    public Dialogo validarTambem(Supplier<String> validacao) {
        this.validacaoExtra = validacao;
        return this;
    }

    /**
     * O que fazer quando tudo estiver valido (normalmente, chamar a facade). Se
     * lancar excecao, a mensagem aparece no formulario e ele continua aberto.
     */
    public Dialogo aoConfirmar(Runnable acao) {
        this.aoConfirmar = acao;
        return this;
    }

    /** Mostra o formulario e espera. @return {@code true} se foi confirmado e a operacao funcionou */
    public boolean mostrar() {
        Window dono = (pai == null) ? null : SwingUtilities.getWindowAncestor(pai);
        dialogo = new JDialog(dono, titulo, Dialog.ModalityType.APPLICATION_MODAL);

        JScrollPane rolagem = new JScrollPane(form,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        rolagem.setBorder(null);
        rolagem.getVerticalScrollBar().setUnitIncrement(16);
        Dimension pref = form.getPreferredSize();
        rolagem.setPreferredSize(new Dimension(pref.width + 24, Math.min(pref.height + 4, 520)));

        mensagem.setForeground(VERMELHO);
        mensagem.setVerticalAlignment(JLabel.TOP);
        mensagem.setPreferredSize(new Dimension(pref.width, 40));
        mensagem.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));

        JButton ok = new JButton("OK");
        JButton cancelar = new JButton("Cancelar");
        ok.addActionListener(e -> confirmar());
        cancelar.addActionListener(e -> dialogo.dispose());
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        botoes.add(ok);
        botoes.add(cancelar);

        JPanel rodape = new JPanel(new BorderLayout());
        rodape.add(mensagem, BorderLayout.CENTER);
        rodape.add(botoes, BorderLayout.SOUTH);

        dialogo.setLayout(new BorderLayout());
        dialogo.add(rolagem, BorderLayout.CENTER);
        dialogo.add(rodape, BorderLayout.SOUTH);
        dialogo.getRootPane().setDefaultButton(ok);
        dialogo.getRootPane().registerKeyboardAction(e -> dialogo.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialogo.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                if (!campos.isEmpty()) {
                    campos.get(0).focar();
                }
            }
        });
        dialogo.pack();
        dialogo.setLocationRelativeTo(pai);
        dialogo.setVisible(true);   // bloqueia ate fechar
        return salvo;
    }

    // ------------------------------------------------------------- internos
    private void confirmar() {
        for (Campo c : campos) {
            c.marcarTocado();   // mostra o aviso de todos os campos errados de uma vez
        }
        for (Campo c : campos) {
            String erro = c.erro();
            if (erro != null) {
                avisar("Corrija o campo \"" + c.rotulo() + "\": " + erro);
                c.focar();
                return;
            }
        }
        String extra = validacaoExtra.get();
        if (extra != null) {
            avisar(extra);
            return;
        }
        try {
            aoConfirmar.run();
        } catch (Exception | ExceptionInInitializerError | NoClassDefFoundError e) {
            avisar(Formularios.mensagemDe(e));   // continua aberto, nada se perde
            return;
        }
        salvo = true;
        dialogo.dispose();
    }

    private void avisar(String texto) {
        mensagem.setText("<html>" + escapar(texto) + "</html>");
    }

    private static String escapar(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static GridBagConstraints restricoes(int x, int y, int largura) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x;
        c.gridy = y;
        c.gridwidth = largura;
        c.anchor = GridBagConstraints.WEST;
        return c;
    }
}
