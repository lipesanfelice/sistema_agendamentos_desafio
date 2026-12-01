package br.com.agendaexames.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import br.com.agendaexames.domain.TipoExame;
import br.com.agendaexames.dto.TipoExameRequest;
import br.com.agendaexames.dto.TipoExameResponse;
import br.com.agendaexames.exception.RecursoNaoEncontradoException;
import br.com.agendaexames.repository.TipoExameRepository;

@ExtendWith(MockitoExtension.class)
class TipoExameServiceTest {

    @Mock
    private TipoExameRepository tipoExameRepository;

    @InjectMocks
    private TipoExameService tipoExameService;

    @Test
    void cadastra() {
        when(tipoExameRepository.save(any(TipoExame.class))).thenAnswer(invocacao -> {
            TipoExame tipo = invocacao.getArgument(0);
            ReflectionTestUtils.setField(tipo, "id", 4L);
            return tipo;
        });

        TipoExameResponse response = tipoExameService.cadastrar(new TipoExameRequest("Ressonância de joelho", 40));

        ArgumentCaptor<TipoExame> captor = ArgumentCaptor.forClass(TipoExame.class);
        verify(tipoExameRepository).save(captor.capture());
        assertThat(captor.getValue().getDuracaoMinutos()).isEqualTo(40);
        assertThat(response).isEqualTo(new TipoExameResponse(4L, "Ressonância de joelho", 40));
    }

    @Test
    void buscarEntidadeInexistenteLanca404() {
        when(tipoExameRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> tipoExameService.buscarEntidade(9L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Tipo de exame 9 não encontrado.");
    }
}
