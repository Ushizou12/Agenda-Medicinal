package view.gui;

import java.awt.Color;
import java.awt.Font;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;

/**
 * Campo de texto que se valida ENQUANTO o usuario digita: a borda fica
 * vermelha e uma mensagem aparece logo abaixo do campo explicando o que esta
 * errado. O aviso so aparece depois que o usuario mexe no campo (ou tenta
 * confirmar), para nao poluir um formulario recem-aberto.
 *
 * <p>As regras espelham as do modelo ({@code Usuario}, {@code Pessoa},
 * {@code Remedio}, {@code Tarefa}, {@code Agenda}) e algumas checagens de bom
 * senso (ex.: altura em metros).</p>
 */
public final class Campo {

    // STRICT + "uuuu": recusa datas que nao existem (31/02) em vez de "arrumar".
    private static final DateTimeFormatter LER_DATA = DateTimeFormatter
            .ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter LER_DATA_HORA = DateTimeFormatter
            .ofPattern("dd/MM/uuuu HH:mm").withResolverStyle(ResolverStyle.STRICT);
    private static final Color VERMELHO = new Color(190, 30, 30);

    private final String rotulo;
    private final JTextComponent entrada;
    private final Function<String, String> validador;
    private final JLabel rotuloLabel;
    private final JLabel erroLabel = new JLabel(" ");   // " " reserva a altura da linha
    private final Border bordaNormal;
    private boolean tocado;

    private Campo(String rotulo, JTextComponent entrada, String inicial, Function<String, String> validador) {
        this.rotulo = rotulo;
        this.entrada = entrada;
        this.validador = validador;
        this.rotuloLabel = new JLabel(rotulo + ":");
        this.bordaNormal = entrada.getBorder();
        if (entrada instanceof JTextField campo) {
            campo.setColumns(24);
        }
        entrada.setText(inicial == null ? "" : inicial);
        erroLabel.setForeground(VERMELHO);
        erroLabel.setFont(erroLabel.getFont().deriveFont(Font.PLAIN, 11f));
        this.tocado = inicial != null && !inicial.isEmpty();   // valor ja preenchido: valida logo

        entrada.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                aoDigitar();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                aoDigitar();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                aoDigitar();
            }
        });
        entrada.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                marcarTocado();   // saiu do campo: ja pode avisar
            }
        });
        atualizarAviso();
    }

    // ------------------------------------------------------------- fabricas
    /** Texto livre; se {@code obrigatorio}, nao aceita vazio nem so espacos. */
    public static Campo texto(String rotulo, String inicial, boolean obrigatorio) {
        return new Campo(rotulo, new JTextField(), inicial,
                t -> (obrigatorio && t.isBlank()) ? "Este campo é obrigatório." : null);
    }

    public static Campo email(String rotulo, String inicial) {
        return new Campo(rotulo, new JTextField(), inicial, t -> {
            if (t.isEmpty()) {
                return "Informe o e-mail.";
            }
            return t.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")
                    ? null : "E-mail inválido. Use o formato nome@site.com (com @ e um ponto).";
        });
    }

    public static Campo senha(String rotulo) {
        return new Campo(rotulo, new JPasswordField(), "", t -> {
            if (t.isEmpty()) {
                return "Informe a senha.";
            }
            return t.length() >= 6 ? null : "A senha precisa ter pelo menos 6 caracteres (agora: " + t.length() + ").";
        });
    }

    public static Campo inteiro(String rotulo, String inicial, int min, int max, String exemplo) {
        return new Campo(rotulo, new JTextField(), inicial, t -> validarInteiro(t, min, max, exemplo));
    }

    public static Campo decimal(String rotulo, String inicial, double min, boolean minExclusivo,
            double max, String exemplo) {
        return new Campo(rotulo, new JTextField(), inicial, t -> validarDecimal(t, min, minExclusivo, max, exemplo));
    }

    public static Campo data(String rotulo, LocalDate inicial) {
        return new Campo(rotulo, new JTextField(), inicial == null ? "" : inicial.format(Formularios.DATA),
                Campo::validarData);
    }

    public static Campo dataHora(String rotulo, LocalDateTime inicial) {
        return new Campo(rotulo, new JTextField(), inicial == null ? "" : inicial.format(Formularios.DATA_HORA),
                Campo::validarDataHora);
    }

    // ----------------------------------------------------------- validadores
    static String validarInteiro(String t, int min, int max, String exemplo) {
        if (t.isEmpty()) {
            return "Informe um número inteiro (ex: " + exemplo + ").";
        }
        if (!t.matches("-?\\d+")) {
            return "Use só números inteiros, sem letras, vírgula ou ponto (ex: " + exemplo + ").";
        }
        long v;
        try {
            v = Long.parseLong(t);
        } catch (NumberFormatException e) {
            return "Número grande demais.";
        }
        if (v < min) {
            return min == 0 ? "Não pode ser negativo." : "Precisa ser maior que zero.";
        }
        if (v > max) {
            return "Valor alto demais (máximo " + max + ").";
        }
        return null;
    }

    static String validarDecimal(String t, double min, boolean minExclusivo, double max, String exemplo) {
        if (t.isEmpty()) {
            return "Informe um número (ex: " + exemplo + ").";
        }
        String normal = t.replace(',', '.');
        if (!normal.matches("-?\\d+(\\.\\d+)?")) {
            return "Use só números, com vírgula ou ponto para as casas decimais (ex: " + exemplo + ").";
        }
        double v = Double.parseDouble(normal);
        if (minExclusivo ? v <= min : v < min) {
            return minExclusivo ? "Precisa ser maior que zero." : "Não pode ser negativo.";
        }
        if (v > max) {
            return "Valor alto demais (máximo " + formatar(max) + ").";
        }
        return null;
    }

    static String validarData(String t) {
        if (t.isEmpty()) {
            return "Informe a data no formato dd/mm/aaaa (ex: 25/12/2026).";
        }
        try {
            LocalDate d = LocalDate.parse(t, LER_DATA);
            return anoRazoavel(d.getYear());
        } catch (DateTimeParseException e) {
            return "Data inválida. Use dd/mm/aaaa e uma data que exista (ex: 25/12/2026).";
        }
    }

    static String validarDataHora(String t) {
        if (t.isEmpty()) {
            return "Informe data e hora no formato dd/mm/aaaa hh:mm (ex: 25/12/2026 14:30).";
        }
        try {
            LocalDateTime d = LocalDateTime.parse(t, LER_DATA_HORA);
            return anoRazoavel(d.getYear());
        } catch (DateTimeParseException e) {
            return "Data/hora inválida. Use dd/mm/aaaa hh:mm, com hora de 00 a 23 (ex: 25/12/2026 14:30).";
        }
    }

    private static String anoRazoavel(int ano) {
        return (ano < 1900 || ano > 2100) ? "O ano precisa estar entre 1900 e 2100." : null;
    }

    private static String formatar(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }

    // ----------------------------------------------------------------- estado
    private void aoDigitar() {
        tocado = true;
        atualizarAviso();
    }

    void marcarTocado() {
        tocado = true;
        atualizarAviso();
    }

    private void atualizarAviso() {
        String erro = erro();
        boolean mostrar = tocado && erro != null;
        erroLabel.setText(mostrar ? erro : " ");
        entrada.setBorder(mostrar
                ? BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(VERMELHO, 2),
                        BorderFactory.createEmptyBorder(1, 3, 1, 3))
                : bordaNormal);
    }

    /** @return a mensagem de erro atual, ou {@code null} se o valor esta valido */
    public String erro() {
        return validador.apply(texto());
    }

    // ---------------------------------------------------------------- acesso
    public String rotulo() {
        return rotulo;
    }

    JLabel rotuloLabel() {
        return rotuloLabel;
    }

    JTextComponent entrada() {
        return entrada;
    }

    JLabel erroLabel() {
        return erroLabel;
    }

    void focar() {
        entrada.requestFocusInWindow();
    }

    /** Texto digitado (sem espacos nas pontas; a senha e devolvida exatamente como digitada). */
    public String texto() {
        if (entrada instanceof JPasswordField senha) {
            return new String(senha.getPassword());
        }
        return entrada.getText().trim();
    }

    /** Valor inteiro; so chame depois de a validacao passar. */
    public int inteiro() {
        return Integer.parseInt(texto());
    }

    /** Valor decimal (aceita virgula); so chame depois de a validacao passar. */
    public double decimal() {
        return Double.parseDouble(texto().replace(',', '.'));
    }

    public LocalDate data() {
        return LocalDate.parse(texto(), LER_DATA);
    }

    public LocalDateTime dataHora() {
        return LocalDateTime.parse(texto(), LER_DATA_HORA);
    }
}
