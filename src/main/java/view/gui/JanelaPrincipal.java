/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package view.gui;

import facade.AgendaFacade;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import util.JPAUtil;

/**
 *
 * @author mathe
 */

/**
 * Janela principal: escolha do usuario no topo e uma aba para cada area do
 * sistema. Toda a regra de negocio continua na {@link AgendaFacade}.
 */
public class JanelaPrincipal extends JFrame {

    private final AgendaFacade facade;
    private final JComboBox<String> cbUsuario = new JComboBox<>();
    private final PainelBase[] paineis;
    private boolean carregando = false;

    public JanelaPrincipal(AgendaFacade facade) {
        super("Agenda Medicinal");
        this.facade = facade;

        PainelCadastro cadastro = new PainelCadastro(facade, this::usuarioAtual, this::recarregarUsuarios);
        PainelRemedios remedios = new PainelRemedios(facade, this::usuarioAtual);
        PainelAgendas agendas = new PainelAgendas(facade, this::usuarioAtual);
        PainelRelatorios relatorios = new PainelRelatorios(facade, this::usuarioAtual);
        paineis = new PainelBase[]{cadastro, remedios, agendas, relatorios};

        JTabbedPane abas = new JTabbedPane();
        abas.addTab("Cadastro", cadastro);
        abas.addTab("Remédios", remedios);
        abas.addTab("Agendas e tarefas", agendas);
        abas.addTab("Relatórios", relatorios);
        abas.addChangeListener(e -> atualizarPaineis());   // sempre mostra dados frescos

        cbUsuario.setPrototypeDisplayValue("usuario_com_nome_comprido");
        cbUsuario.addActionListener(e -> {
            if (!carregando) {
                atualizarPaineis();
            }
        });

        JPanel topo = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        topo.add(new JLabel("Usuário:"));
        topo.add(cbUsuario);
        topo.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, java.awt.Color.LIGHT_GRAY));

        setLayout(new BorderLayout());
        add(topo, BorderLayout.NORTH);
        add(abas, BorderLayout.CENTER);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                JPAUtil.fechar();   // fecha o banco antes de sair
            }
        });
        setSize(900, 560);
        setLocationRelativeTo(null);

        recarregarUsuarios(null);
    }

    private String usuarioAtual() {
        return (String) cbUsuario.getSelectedItem();
    }

    /** Relê os usuarios do banco; se {@code selecionar} nao for nulo, ele fica escolhido. */
    private void recarregarUsuarios(String selecionar) {
        Formularios.executar(this, () -> {
            String anterior = (selecionar != null) ? selecionar : usuarioAtual();
            carregando = true;
            try {
                cbUsuario.removeAllItems();
                facade.listarUsuarios().forEach(cbUsuario::addItem);
                if (anterior != null) {
                    cbUsuario.setSelectedItem(anterior);
                }
            } finally {
                carregando = false;
            }
            atualizarPaineis();
        });
    }

    private void atualizarPaineis() {
        for (PainelBase p : paineis) {
            Formularios.executar(this, p::atualizar);
        }
    }
}