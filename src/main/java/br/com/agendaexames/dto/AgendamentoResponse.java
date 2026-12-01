package br.com.agendaexames.dto;

import java.time.LocalDateTime;

import br.com.agendaexames.domain.StatusAgendamento;
import io.swagger.v3.oas.annotations.media.Schema;

/** Formato do enunciado: paciente, sala e tipo de exame vêm resumidos; motivoCancelamento sai null quando não há. */
@Schema(description = "Agendamento, com paciente, sala e tipo de exame resumidos.")
public record AgendamentoResponse(
        @Schema(example = "5") Long id,
        PacienteResumoResponse paciente,
        SalaResumoResponse sala,
        TipoExameResumoResponse tipoExame,
        @Schema(example = "2027-12-10T08:30:00") LocalDateTime inicio,
        @Schema(description = "Calculado: início + duração do tipo de exame.", example = "2027-12-10T08:45:00")
        LocalDateTime fim,
        @Schema(example = "AGENDADO") StatusAgendamento status,
        @Schema(description = "Preenchido só quando o status é CANCELADO.", nullable = true, example = "null")
        String motivoCancelamento) {

    @Schema(description = "Paciente (resumo).")
    public record PacienteResumoResponse(
            @Schema(example = "3") Long id,
            @Schema(example = "Carla Mendes Souza") String nome) {
    }

    @Schema(description = "Sala (resumo).")
    public record SalaResumoResponse(
            @Schema(example = "1") Long id,
            @Schema(example = "Sala RX 1") String nome) {
    }

    @Schema(description = "Tipo de exame (resumo).")
    public record TipoExameResumoResponse(
            @Schema(example = "1") Long id,
            @Schema(example = "Raio-X de tórax") String nome,
            @Schema(example = "15") Integer duracaoMinutos) {
    }
}
