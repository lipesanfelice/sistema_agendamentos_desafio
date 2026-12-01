package br.com.agendaexames.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.data.jpa.domain.Specification;

import br.com.agendaexames.domain.Agendamento;
import br.com.agendaexames.domain.StatusAgendamento;

/**
 * Filtros da agenda do dia, combináveis com and(). Filtro não informado vira Specification.unrestricted()
 * (não acrescenta nada ao WHERE), então a consulta final só tem as condições realmente pedidas.
 *
 * Alternativa evitada: uma JPQL fixa com "(:salaId IS NULL OR a.sala.id = :salaId)". Com o parâmetro nulo,
 * o PostgreSQL não consegue deduzir o tipo dele ("could not determine data type of parameter"), exigindo
 * casts; e a condição "OU" atrapalha o planejador a escolher o índice certo. Aqui cada filtro é uma
 * condição simples, presente só quando faz sentido.
 */
public final class AgendamentoSpecs {

    private AgendamentoSpecs() {
    }

    /**
     * "Do dia" = início em [data 00:00, data+1 00:00). Compara a coluna inicio diretamente com dois
     * limites, o que permite usar os índices em (inicio) e (sala_id, inicio).
     */
    public static Specification<Agendamento> doDia(LocalDate data) {
        LocalDateTime inicioDoDia = data.atStartOfDay();
        LocalDateTime inicioDoDiaSeguinte = data.plusDays(1).atStartOfDay();
        return (root, query, cb) -> cb.and(
                cb.greaterThanOrEqualTo(root.get("inicio"), inicioDoDia),
                cb.lessThan(root.get("inicio"), inicioDoDiaSeguinte));
    }

    public static Specification<Agendamento> daSala(Long salaId) {
        if (salaId == null) {
            return Specification.unrestricted();
        }
        // sala.id é a própria FK (sala_id): não gera join.
        return (root, query, cb) -> cb.equal(root.get("sala").get("id"), salaId);
    }

    public static Specification<Agendamento> comStatus(StatusAgendamento status) {
        if (status == null) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }
}
