package br.com.agendaexames.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.agendaexames.domain.TipoExame;

public interface TipoExameRepository extends JpaRepository<TipoExame, Long> {
}
