package br.com.agendaexames.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.agendaexames.domain.Sala;

public interface SalaRepository extends JpaRepository<Sala, Long> {
}
