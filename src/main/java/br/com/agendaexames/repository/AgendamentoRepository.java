package br.com.agendaexames.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.agendaexames.domain.Agendamento;

public interface AgendamentoRepository extends JpaRepository<Agendamento, Long> {
}
