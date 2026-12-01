package br.com.agendaexames.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Tipo de exame cadastrado.")
public record TipoExameResponse(
        @Schema(example = "4") Long id,
        @Schema(example = "Ressonância de joelho") String nome,
        @Schema(example = "40") Integer duracaoMinutos) {
}
