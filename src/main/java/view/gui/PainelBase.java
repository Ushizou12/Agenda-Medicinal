/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package view.gui;

import exception.RegraException;
import facade.AgendaFacade;
import java.util.function.Supplier;
import javax.swing.JButton;
import javax.swing.JPanel;

/**
 *
 * @author mathe
 */

/**
 * Base das abas: guarda a facade, sabe qual e o usuario selecionado na janela
 * principal e cria botoes cujo clique ja trata os erros.
 */
public abstract class PainelBase extends JPanel {

    protected final AgendaFacade facade;
    private final Supplier<String> usuarioAtual;

    protected PainelBase(AgendaFacade facade, Supplier<String> usuarioAtual) {
        this.facade = facade;
        this.usuarioAtual = usuarioAtual;
    }

    /** Recarrega da facade os dados exibidos nesta aba. */
    public abstract void atualizar();

    /** Usuario selecionado, ou {@code null} se nao ha nenhum. */
    protected String usuarioOuNull() {
        return usuarioAtual.get();
    }

    /** Usuario selecionado; falha com mensagem amigavel se nao ha nenhum. */
    protected String usuario() {
        String u = usuarioAtual.get();
        if (u == null) {
            throw new RegraException("Selecione ou cadastre um usuário primeiro.");
        }
        return u;
    }

    protected JButton botao(String texto, Runnable acao) {
        JButton b = new JButton(texto);
        b.addActionListener(e -> Formularios.executar(this, acao));
        return b;
    }
}