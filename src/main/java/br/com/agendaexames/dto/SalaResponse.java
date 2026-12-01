package br.com.agendaexames.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Sala cadastrada.")
public record SalaResponse(
        @Schema(example = "5") Long id,
        @Schema(example = "Sala RM 1") String nome,
        @Schema(example = "true") boolean ativa) {
}
