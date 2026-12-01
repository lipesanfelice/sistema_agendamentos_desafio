package br.com.agendaexames.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tipo_exame")
public class TipoExame {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome", nullable = false, length = 150)
    private String nome;

    /** Sempre maior que zero (CHECK ck_tipo_exame_duracao). */
    @Column(name = "duracao_minutos", nullable = false)
    private Integer duracaoMinutos;

    /** Exigido pelo JPA. */
    protected TipoExame() {
    }

    /**
     * Cria um tipo de exame. A duração positiva já é validada no DTO e no banco (CHECK); a entidade
     * também a garante, para que nunca exista em memória um tipo de exame que geraria um agendamento
     * com fim igual ou anterior ao início.
     */
    public TipoExame(String nome, Integer duracaoMinutos) {
        if (duracaoMinutos == null || duracaoMinutos <= 0) {
            throw new IllegalArgumentException("A duração deve ser maior que zero.");
        }
        this.nome = nome.trim();
        this.duracaoMinutos = duracaoMinutos;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public Integer getDuracaoMinutos() {
        return duracaoMinutos;
    }
}
