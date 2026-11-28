/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package view.gui;

import dao.AgendaDAOJpa;
import dao.CadastroDAOJpa;
import dao.TarefaDAOJpa;
import facade.AgendaFacade;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 *
 * @author mathe
 */

/**
 * Ponto de entrada da interface grafica (equivalente grafico de {@code view.Main}).
 */
public class MainGui {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignorada) {
                // segue com o visual padrao do Swing
            }
            AgendaFacade facade = new AgendaFacade(new CadastroDAOJpa(), new TarefaDAOJpa(), new AgendaDAOJpa());
            new JanelaPrincipal(facade).setVisible(true);
        });
    }
}