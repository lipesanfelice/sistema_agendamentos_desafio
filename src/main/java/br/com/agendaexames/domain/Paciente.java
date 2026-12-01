package br.com.agendaexames.domain;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "paciente")
public class Paciente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome", nullable = false, length = 150)
    private String nome;

    /** Só os 11 dígitos, sem máscara. */
    @Column(name = "cpf", nullable = false, length = 11, unique = true)
    private String cpf;

    @Column(name = "data_nascimento", nullable = false)
    private LocalDate dataNascimento;

    @Column(name = "telefone", length = 20)
    private String telefone;

    @Column(name = "email", length = 150)
    private String email;

    /** Exigido pelo JPA. */
    protected Paciente() {
    }

    /**
     * Cria um paciente com os dados já validados. O CPF deve vir normalizado (só números).
     * O nome perde os espaços das pontas; telefone e e-mail em branco viram null (são opcionais).
     */
    public Paciente(String nome, String cpf, LocalDate dataNascimento, String telefone, String email) {
        this.nome = nome.trim();
        this.cpf = cpf;
        this.dataNascimento = dataNascimento;
        this.telefone = textoOuNull(telefone);
        this.email = textoOuNull(email);
    }

    private static String textoOuNull(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getCpf() {
        return cpf;
    }

    public LocalDate getDataNascimento() {
        return dataNascimento;
    }

    public String getTelefone() {
        return telefone;
    }

    public String getEmail() {
        return email;
    }
}
