package br.com.agendaexames.mapper;

import br.com.agendaexames.domain.Sala;
import br.com.agendaexames.dto.SalaRequest;
import br.com.agendaexames.dto.SalaResponse;

public final class SalaMapper {

    private SalaMapper() {
    }

    public static Sala toEntity(SalaRequest request) {
        return new Sala(request.nome(), request.ativa());
    }

    public static SalaResponse toResponse(Sala sala) {
        return new SalaResponse(sala.getId(), sala.getNome(), sala.isAtiva());
    }
}
