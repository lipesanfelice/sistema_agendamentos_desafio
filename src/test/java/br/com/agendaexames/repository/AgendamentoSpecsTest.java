package br.com.agendaexames.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import br.com.agendaexames.domain.Agendamento;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;

/**
 * Testa a montagem dos filtros sem banco, com a Criteria API mockada.
 * Se os filtros trazem os registros certos é verificado contra o PostgreSQL nos testes de integração.
 */
class AgendamentoSpecsTest {

    @Test
    void filtrosNaoInformadosNaoAcrescentamCondicao() {
        // unrestricted() não gera predicado: o WHERE fica só com o que foi pedido.
        assertThat(AgendamentoSpecs.daSala(null).toPredicate(null, null, null)).isNull();
        assertThat(AgendamentoSpecs.comStatus(null).toPredicate(null, null, null)).isNull();
    }

    @Test
    @SuppressWarnings("unchecked")
    void doDiaVaiDaMeiaNoiteAteAntesDaMeiaNoiteSeguinte() {
        Root<Agendamento> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path<LocalDateTime> inicio = mock(Path.class);
        when(root.<LocalDateTime>get("inicio")).thenReturn(inicio);

        AgendamentoSpecs.doDia(LocalDate.of(2027, 12, 10)).toPredicate(root, query, cb);

        // [10/12 00:00, 11/12 00:00): inclui a meia-noite do dia e exclui a do dia seguinte.
        verify(cb).greaterThanOrEqualTo(inicio, LocalDateTime.of(2027, 12, 10, 0, 0));
        verify(cb).lessThan(inicio, LocalDateTime.of(2027, 12, 11, 0, 0));
    }
}
