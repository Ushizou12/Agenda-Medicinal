/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package view.gui;

import dto.CadastroDTO;
import dto.RemedioDTO;
import dto.TarefaDTO;
import exception.RegraException;
import java.awt.Component;
import java.awt.GridLayout;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import model.Categoria;

/**
 *
 * @author mathe
 */

/**
 * Utilitarios e formularios da interface grafica: tratamento de erros
 * (mesmas regras do {@code command.Menu}), conversao de texto e os dialogos
 * que devolvem DTOs prontos para a Facade (equivalente grafico do
 * {@code LeitorConsole}).
 */
public final class Formularios {

    public static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Formularios() {
    }

    // ---------------------------------------------------------------- erros
    /** Executa a acao e mostra uma janela de erro amigavel se algo falhar. */
    public static void executar(Component pai, Runnable acao) {
        try {
            acao.run();
        } catch (NumberFormatException e) {
            erro(pai, "Valor numérico inválido.");
        } catch (DateTimeException e) {
            erro(pai, "Data ou hora inválida. Use dd/MM/aaaa e dd/MM/aaaa HH:mm.");
        } catch (IllegalArgumentException e) {
            erro(pai, e.getMessage());
        } catch (RegraException e) {
            erro(pai, e.getMessage());
        } catch (Exception e) {
            erro(pai, "Erro inesperado: " + e.getMessage());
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

    // ------------------------------------------------------ montagem de forms
    /** Monta um painel de duas colunas a partir de pares rotulo/componente. */
    public static JPanel painel(Object... rotuloEComponente) {
        JPanel p = new JPanel(new GridLayout(0, 2, 8, 6));
        for (int i = 0; i < rotuloEComponente.length; i += 2) {
            p.add(new JLabel((String) rotuloEComponente[i]));
            p.add((JComponent) rotuloEComponente[i + 1]);
        }
        return p;
    }

    /** Mostra o formulario com OK/Cancelar; {@code true} se o usuario confirmou. */
    public static boolean confirmar(Component pai, String titulo, JComponent formulario) {
        return JOptionPane.showConfirmDialog(pai, formulario, titulo,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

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

    // ------------------------------------------------------------ conversoes
    public static int inteiroNaoNegativo(String texto) {
        int valor = Integer.parseInt(texto.trim());
        if (valor < 0) {
            throw new IllegalArgumentException("Não são permitidos valores negativos.");
        }
        return valor;
    }

    public static double decimalNaoNegativo(String texto) {
        double valor = Double.parseDouble(texto.trim().replace(',', '.'));
        if (valor < 0) {
            throw new IllegalArgumentException("Não são permitidos valores negativos.");
        }
        return valor;
    }

    // ------------------------------------------------------------- dialogos
    /** @return o remedio digitado, ou {@code null} se o usuario cancelou */
    public static RemedioDTO pedirRemedio(Component pai) {
        JTextField nome = new JTextField();
        JTextField descricao = new JTextField();
        JTextField qtd = new JTextField();
        JTextField inicio = new JTextField(LocalDate.now().format(DATA));
        JTextField preco = new JTextField();
        JTextField porDia = new JTextField();

        JPanel form = painel(
                "Nome do remédio:", nome,
                "Descrição:", descricao,
                "Quantidade de pílulas:", qtd,
                "Início da medicação (dd/MM/aaaa):", inicio,
                "Preço:", preco,
                "Pílulas por dia:", porDia);
        if (!confirmar(pai, "Novo remédio", form)) {
            return null;
        }
        return new RemedioDTO(null, nome.getText().trim(), descricao.getText().trim(),
                inteiroNaoNegativo(qtd.getText()),
                LocalDate.parse(inicio.getText().trim(), DATA),
                decimalNaoNegativo(preco.getText()),
                inteiroNaoNegativo(porDia.getText()));
    }

    /** @return a tarefa digitada, ou {@code null} se o usuario cancelou */
    public static TarefaDTO pedirTarefa(Component pai) {
        JTextField titulo = new JTextField();
        JTextField descricao = new JTextField();
        JTextField prazo = new JTextField(LocalDateTime.now().plusDays(1).withSecond(0).withNano(0)
                .format(DATA_HORA));
        JComboBox<Categoria> categoria = new JComboBox<>(Categoria.values());
        categoria.setRenderer(renderer(Categoria.class, Categoria::getUso, ""));
        JSpinner prioridade = new JSpinner(new SpinnerNumberModel(2, 1, 3, 1));
        JCheckBox concluida = new JCheckBox("Concluída");

        JPanel form = painel(
                "Título da tarefa:", titulo,
                "Descrição:", descricao,
                "Prazo (dd/MM/aaaa HH:mm):", prazo,
                "Categoria:", categoria,
                "Prioridade (1 a 3):", prioridade,
                "", concluida);
        if (!confirmar(pai, "Nova tarefa", form)) {
            return null;
        }
        return new TarefaDTO(null, titulo.getText().trim(), descricao.getText().trim(),
                LocalDateTime.parse(prazo.getText().trim(), DATA_HORA),
                (Categoria) categoria.getSelectedItem(),
                (Integer) prioridade.getValue(),
                concluida.isSelected());
    }

    /**
     * Pede os dados do usuario/pessoa e depois um ou mais remedios (o cadastro
     * exige ao menos um).
     *
     * @return o cadastro, ou {@code null} se o usuario cancelou
     */
    public static CadastroDTO pedirCadastro(Component pai) {
        JTextField usuario = new JTextField();
        JTextField email = new JTextField();
        JPasswordField senha = new JPasswordField();
        JTextField pessoa = new JTextField();
        JTextField idade = new JTextField();
        JTextField altura = new JTextField();
        JTextField peso = new JTextField();

        JPanel form = painel(
                "Nome do usuário:", usuario,
                "E-mail:", email,
                "Senha (mín. 6 caracteres):", senha,
                "Nome da pessoa:", pessoa,
                "Idade:", idade,
                "Altura (ex: 1.75):", altura,
                "Peso (ex: 78.5):", peso);
        if (!confirmar(pai, "Novo cadastro", form)) {
            return null;
        }
        // valida os numeros ANTES de pedir os remedios
        int idadeNum = inteiroNaoNegativo(idade.getText());
        double alturaNum = decimalNaoNegativo(altura.getText());
        double pesoNum = decimalNaoNegativo(peso.getText());

        List<RemedioDTO> remedios = new ArrayList<>();
        do {
            RemedioDTO r = pedirRemedio(pai);
            if (r == null) {
                if (remedios.isEmpty()) {
                    return null;   // cancelou sem informar nenhum remedio
                }
                break;
            }
            remedios.add(r);
        } while (perguntar(pai, "Adicionar outro remédio?"));

        return new CadastroDTO(usuario.getText().trim(), email.getText().trim(),
                new String(senha.getPassword()), pessoa.getText().trim(),
                idadeNum, alturaNum, pesoNum, remedios);
    }
}