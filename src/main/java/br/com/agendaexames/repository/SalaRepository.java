package br.com.agendaexames.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.agendaexames.domain.Sala;

public interface SalaRepository extends JpaRepository<Sala, Long> {

    /** "sala rx 1" e "Sala RX 1" são o mesmo nome. O nome deve chegar sem espaços nas pontas. */
    boolean existsByNomeIgnoreCase(String nome);
}
