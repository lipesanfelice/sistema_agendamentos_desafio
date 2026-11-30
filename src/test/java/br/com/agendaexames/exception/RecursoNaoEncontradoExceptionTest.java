package br.com.agendaexames.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RecursoNaoEncontradoExceptionTest {

    @Test
    void fabricasUsamCodigoEConcordanciaDeGeneroCertos() {
        assertThat(RecursoNaoEncontradoException.paciente(99L))
                .hasMessage("Paciente 99 não encontrado.")
                .extracting(NegocioException::getCodigo).isEqualTo("PACIENTE_NAO_ENCONTRADO");
        assertThat(RecursoNaoEncontradoException.sala(9L))
                .hasMessage("Sala 9 não encontrada.")
                .extracting(NegocioException::getCodigo).isEqualTo("SALA_NAO_ENCONTRADA");
        assertThat(RecursoNaoEncontradoException.tipoExame(9L))
                .hasMessage("Tipo de exame 9 não encontrado.")
                .extracting(NegocioException::getCodigo).isEqualTo("TIPO_EXAME_NAO_ENCONTRADO");
        assertThat(RecursoNaoEncontradoException.agendamento(9L))
                .hasMessage("Agendamento 9 não encontrado.")
                .extracting(NegocioException::getCodigo).isEqualTo("AGENDAMENTO_NAO_ENCONTRADO");
    }
}
