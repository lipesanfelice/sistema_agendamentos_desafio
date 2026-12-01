package br.com.agendaexames.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "sala")
public class Sala {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Único sem diferenciar maiúsculas/minúsculas (índice uk_sala_nome em lower(nome)). */
    @Column(name = "nome", nullable = false, length = 100)
    private String nome;

    @Column(name = "ativa", nullable = false)
    private boolean ativa;

    /** Exigido pelo JPA. */
    protected Sala() {
    }

    /**
     * Cria uma sala com o nome sem espaços nas pontas. "ativa" é opcional no cadastro: nula vira true.
     */
    public Sala(String nome, Boolean ativa) {
        this.nome = nome.trim();
        this.ativa = ativa == null || ativa;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public boolean isAtiva() {
        return ativa;
    }
}
