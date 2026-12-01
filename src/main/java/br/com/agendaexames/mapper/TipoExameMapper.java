package br.com.agendaexames.mapper;

import br.com.agendaexames.domain.TipoExame;
import br.com.agendaexames.dto.TipoExameRequest;
import br.com.agendaexames.dto.TipoExameResponse;

public final class TipoExameMapper {

    private TipoExameMapper() {
    }

    public static TipoExame toEntity(TipoExameRequest request) {
        return new TipoExame(request.nome(), request.duracaoMinutos());
    }

    public static TipoExameResponse toResponse(TipoExame tipoExame) {
        return new TipoExameResponse(tipoExame.getId(), tipoExame.getNome(), tipoExame.getDuracaoMinutos());
    }
}
