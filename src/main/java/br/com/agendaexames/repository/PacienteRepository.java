package br.com.agendaexames.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.agendaexames.domain.Paciente;

public interface PacienteRepository extends JpaRepository<Paciente, Long> {

    /** O CPF deve chegar já normalizado (só números), que é como fica gravado. */
    boolean existsByCpf(String cpf);
}
