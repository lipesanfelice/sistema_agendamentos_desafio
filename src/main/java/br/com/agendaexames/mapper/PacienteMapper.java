package br.com.agendaexames.mapper;

import br.com.agendaexames.domain.Cpf;
import br.com.agendaexames.domain.Paciente;
import br.com.agendaexames.dto.PacienteRequest;
import br.com.agendaexames.dto.PacienteResponse;

/** Conversão entre Paciente e seus DTOs. Funções puras: sem estado e sem dependências. */
public final class PacienteMapper {

    private PacienteMapper() {
    }

    public static Paciente toEntity(PacienteRequest request) {
        return new Paciente(
                request.nome(),
                Cpf.normalizar(request.cpf()),
                request.dataNascimento(),
                request.telefone(),
                request.email());
    }

    public static PacienteResponse toResponse(Paciente paciente) {
        return new PacienteResponse(
                paciente.getId(),
                paciente.getNome(),
                paciente.getCpf(),
                paciente.getDataNascimento(),
                paciente.getTelefone(),
                paciente.getEmail());
    }
}
