package model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

/**
 * Representa um item de agenda, que pode estar vinculado a zero, um ou vários
 * remédios e possui uma lista de tarefas (zero, uma ou várias).
 *
 * <p>As tarefas pertencem à agenda: ao remover a agenda, todas as suas tarefas
 * são removidas junto ({@code cascade = ALL}); ao tirar uma tarefa da lista, ela
 * é apagada do banco ({@code orphanRemoval = true}).</p>
 *
 * @author Ushizou
 */

@Entity
public class Agenda {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private LocalDateTime data;
    private String nome;
    private String descricao;
    
    // Uma agenda pode ter VARIOS remedios (e um remedio pode estar em varias
    // agendas): tabela de juncao agenda_remedios. Se um remedio for apagado, a
    // agenda continua existindo, so perde o vinculo (ver Cadastro.removerRemedio).
    // FetchMode.SELECT: evita MultipleBagFetchException (varias listas EAGER).
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "agenda_remedios",
            joinColumns = @JoinColumn(name = "agenda_id"),
            inverseJoinColumns = @JoinColumn(name = "remedio_id"))
    @Fetch(FetchMode.SELECT)
    @OrderBy("id")
    private List<Remedio> remedios = new ArrayList<>();
    
    // Lado inverso (mappedBy): a chave estrangeira fica em Tarefa.agenda.
    // ALL: salvar/atualizar/REMOVER a agenda faz o mesmo com as tarefas.
    // orphanRemoval: tarefa retirada da lista e apagada do banco.
    // FetchMode.SELECT: evita MultipleBagFetchException (Cadastro ja tem outras
    // listas EAGER); a lista continua sendo carregada junto com a agenda.
    @OneToMany(mappedBy = "agenda", cascade = CascadeType.ALL,
            orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SELECT)
    @OrderBy("id")
    private List<Tarefa> tarefas = new ArrayList<>();
    
    private boolean concluida;
    
    protected Agenda() { }
    
    /**
     * Cria um item de agenda a partir do {@link Builder}. As tarefas do builder
     * (se houver) são vinculadas à nova agenda.
     *
     * @param builder dados da agenda; data e nome não podem ser nulos/vazios
     * @throws IllegalArgumentException se {@code data}, {@code nome} ou
     * {@code descricao} forem inválidos
     */
    public Agenda(Builder builder) {
        setData(builder.data);
        setNome(builder.nome);
        setDescricao(builder.descricao);
        builder.remedios.forEach(this::adicionarRemedio);
        this.concluida = builder.concluida;
        builder.tarefas.forEach(this::adicionarTarefa);
    }
    
    /**
     * @return o id da Agenda
     */
    public Long getId() {
        return id;
    }

    /**
     * @return a data e hora do compromisso
     */
    public LocalDateTime getData() {
        return data;
    }
    
    /**
     * Define o id da agenda.
     *
     * @param id id da agenda;
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Define a data e hora do compromisso.
     *
     * @param data data e hora; não pode ser nula
     * @throws IllegalArgumentException se {@code data} for nula
     */
    public void setData(LocalDateTime data) {
        if (data == null) {
            throw new IllegalArgumentException("Data nao pode ser nula.");
        }
        this.data = data;
    }

    /**
     * @return o nome do compromisso
     */
    public String getNome() {
        return nome;
    }

    /**
     * Define o nome do compromisso.
     *
     * @param nome nome do compromisso; não pode ser nulo ou vazio
     * @throws IllegalArgumentException se {@code nome} for nulo ou vazio
     */
    public void setNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome nao pode ser vazio.");
        }
        this.nome = nome;
    }

    /**
     * @return a descrição do compromisso
     */
    public String getDescricao() {
        return descricao;
    }

    /**
     * Define a descrição do compromisso.
     *
     * @param descricao descrição do compromisso
     * @throws IllegalArgumentException se {@code nome} for nulo ou vazio
     */
    public void setDescricao(String descricao) {
        if (descricao == null || descricao.isBlank()) {
            throw new IllegalArgumentException("Descricao nao pode ser vazio.");
        }
        this.descricao = descricao;
    }

    /**
     * @return as tarefas desta agenda (visão somente leitura; para alterar use
     * {@link #adicionarTarefa(Tarefa)} e {@link #removerTarefaPorId(Long)})
     */
    public List<Tarefa> getTarefas() {
        return Collections.unmodifiableList(tarefas);
    }

    /**
     * Adiciona uma tarefa a esta agenda, tornando-a dona da tarefa.
     *
     * @param tarefa tarefa a adicionar; não pode ser nula
     * @throws IllegalArgumentException se {@code tarefa} for nula
     */
    public void adicionarTarefa(Tarefa tarefa) {
        if (tarefa == null) {
            throw new IllegalArgumentException("Tarefa nao pode ser nula.");
        }
        tarefa.setAgenda(this);
        tarefas.add(tarefa);
    }

    /**
     * Remove desta agenda a tarefa de id informado. Como a lista usa
     * {@code orphanRemoval}, a tarefa é apagada do banco quando a agenda for
     * salva. A busca é feita pelo id (e não por {@code equals}) porque duas
     * tarefas diferentes podem ter exatamente os mesmos dados.
     *
     * @param id id da tarefa a remover
     * @return {@code true} se a tarefa estava nesta agenda e foi removida
     */
    public boolean removerTarefaPorId(Long id) {
        if (id == null) {
            return false;
        }
        Iterator<Tarefa> it = tarefas.iterator();
        while (it.hasNext()) {
            if (id.equals(it.next().getId())) {
                it.remove();
                return true;
            }
        }
        return false;
    }

    /**
     * @return {@code true} se o item de agenda já foi concluído
     */
    public boolean isConcluida() {
        return concluida;
    }

    /**
     * Define se o item de agenda está concluído.
     *
     * @param concluida {@code true} se concluído
     */
    public void setConcluida(boolean concluida) {
        this.concluida = concluida;
    }

    /**
     * @return os remédios vinculados a este item de agenda (visão somente
     * leitura; lista vazia se não houver nenhum)
     */
    public List<Remedio> getRemedios() {
        return Collections.unmodifiableList(remedios);
    }

    /**
     * Vincula um remédio a esta agenda. Se ele já estiver vinculado, nada
     * acontece.
     *
     * @param remedio remédio a vincular; não pode ser nulo
     * @throws IllegalArgumentException se {@code remedio} for nulo
     */
    public void adicionarRemedio(Remedio remedio) {
        if (remedio == null) {
            throw new IllegalArgumentException("Remedio nao pode ser nulo.");
        }
        if (remedios.stream().noneMatch(r -> mesmoRemedio(r, remedio))) {
            remedios.add(remedio);
        }
    }

    /**
     * Desvincula um remédio desta agenda (o remédio em si não é apagado).
     *
     * @param remedio remédio a desvincular
     * @return {@code true} se ele estava vinculado
     */
    public boolean removerRemedio(Remedio remedio) {
        return remedios.removeIf(r -> mesmoRemedio(r, remedio));
    }

    /** Remove todos os vínculos com remédios sem excluir os próprios remédios.
     * Usado antes de excluir o cadastro, pois os remédios pertencem ao cadastro
     * e também podem estar referenciados pela tabela de junção desta agenda.
     */
    public void desvincularTodosRemedios() {
        remedios.clear();
    }

    /**
     * Troca todos os remédios vinculados pelos informados.
     *
     * @param novos novos remédios (pode ser vazio, não pode ser nulo)
     */
    public void definirRemedios(List<Remedio> novos) {
        if (novos == null) {
            throw new IllegalArgumentException("Lista de remedios nao pode ser nula.");
        }
        remedios.clear();
        novos.forEach(this::adicionarRemedio);
    }

    /** Compara pelo id (ou pela propria instancia, se ainda nao foi salvo). */
    private static boolean mesmoRemedio(Remedio a, Remedio b) {
        if (a == null || b == null) {
            return false;
        }
        return a == b || (a.getId() != null && a.getId().equals(b.getId()));
    }

    /**
     * Consulta o status de estoque dos remédios vinculados a este item de
     * agenda.
     *
     * @return "Nome - status" de cada remédio, separados por "; ", ou uma
     * mensagem indicando que não há remédio vinculado
     */
    public String getStatusRemedio() {
        if (remedios.isEmpty()) {
            return "Nenhum remédio vinculado";
        }
        return remedios.stream()
                .map(r -> r.getNome() + " - " + r.getStatusMedicacao())
                .collect(Collectors.joining("; "));
    }

    @Override
    public int hashCode() {
        int hash = 7;
        hash = 89 * hash + Objects.hashCode(this.data);
        hash = 89 * hash + Objects.hashCode(this.nome);
        hash = 89 * hash + Objects.hashCode(this.descricao);
        hash = 89 * hash + (this.concluida ? 1 : 0);
        return hash;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        final Agenda other = (Agenda) obj;
        if (this.concluida != other.concluida) {
            return false;
        }
        if (!Objects.equals(this.nome, other.nome)) {
            return false;
        }
        if (!Objects.equals(this.descricao, other.descricao)) {
            return false;
        }
        return Objects.equals(this.data, other.data);
    }

    @Override
    public String toString() {
        return """
           ========================================
                         ITEM DA AGENDA
           ========================================
           Compromisso       : %s
           Data e Hora       : %s
           Descricao         : %s
           Status            : %s
           Remedio Vinculado : %s
           Tarefas           : %s
           ========================================
           """.formatted(
                nome,
                data,
                descricao,
                concluida ? "Concluído" : "Pendente",
                remedios.isEmpty() ? "Nenhum" : getStatusRemedio(),
                tarefas.isEmpty() ? "Nenhuma"
                        : tarefas.stream().map(Tarefa::getNome).collect(Collectors.joining(", "))
        );

    }

    public static class Builder {

        private LocalDateTime data;
        private String nome;
        private String descricao;
        private final List<Remedio> remedios = new ArrayList<>();
        private final List<Tarefa> tarefas = new ArrayList<>();
        private boolean concluida;

        public Builder(LocalDateTime data, String nome, String descricao) {
            this.data = data;
            this.nome = nome;
            this.descricao = descricao;
        }

        /** Vincula um remedio; pode ser chamado varias vezes ({@code null} e ignorado). */
        public Builder remedio(Remedio remedio) {
            if (remedio != null) {
                this.remedios.add(remedio);
            }
            return this;
        }

        /** Vincula varios remedios de uma vez. */
        public Builder remedios(List<Remedio> remedios) {
            remedios.forEach(this::remedio);
            return this;
        }

        /** Acrescenta uma tarefa; pode ser chamado varias vezes. */
        public Builder tarefa(Tarefa tarefa) {
            this.tarefas.add(tarefa);
            return this;
        }

        public Builder concluida(boolean concluida) {
            this.concluida = concluida;
            return this;
        }

        public Agenda build() {
            return new Agenda(this);
        }
    }

}
