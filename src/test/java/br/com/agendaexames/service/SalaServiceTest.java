package br.com.agendaexames.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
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

import br.com.agendaexames.domain.Sala;
import br.com.agendaexames.dto.SalaRequest;
import br.com.agendaexames.dto.SalaResponse;
import br.com.agendaexames.exception.ConflitoException;
import br.com.agendaexames.exception.RecursoNaoEncontradoException;
import br.com.agendaexames.repository.SalaRepository;

@ExtendWith(MockitoExtension.class)
class SalaServiceTest {

    @Mock
    private SalaRepository salaRepository;

    @InjectMocks
    private SalaService salaService;

    @Test
    void cadastraAtivaQuandoAtivaForOmitida() {
        simularSaveComId(5L);

        SalaResponse response = salaService.cadastrar(new SalaRequest("Sala RM 1", null));

        assertThat(salvo().isAtiva()).isTrue();
        assertThat(response).isEqualTo(new SalaResponse(5L, "Sala RM 1", true));
    }

    @Test
    void respeitaAtivaFalse() {
        simularSaveComId(6L);

        SalaResponse response = salaService.cadastrar(new SalaRequest("Sala RM 2", false));

        assertThat(salvo().isAtiva()).isFalse();
        assertThat(response.ativa()).isFalse();
    }

    @Test
    void tiraOsEspacosDasPontasDoNomeAntesDeChecarEGravar() {
        simularSaveComId(5L);

        salaService.cadastrar(new SalaRequest("  Sala RM 1  ", true));

        verify(salaRepository).existsByNomeIgnoreCase("Sala RM 1");
        assertThat(salvo().getNome()).isEqualTo("Sala RM 1");
    }

    @Test
    void recusaNomeDuplicadoComCaixaDiferente() {
        // O repositório compara ignorando a caixa: "sala rx 1" existe como "Sala RX 1" na massa inicial.
        when(salaRepository.existsByNomeIgnoreCase("sala rx 1")).thenReturn(true);

        assertThatThrownBy(() -> salaService.cadastrar(new SalaRequest("  sala rx 1 ", null)))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Já existe sala com o nome 'sala rx 1'.")
                .extracting("codigo").isEqualTo("SALA_DUPLICADA");
        verify(salaRepository, never()).save(any());
    }

    @Test
    void buscarEntidadeInexistenteLanca404() {
        when(salaRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> salaService.buscarEntidade(9L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Sala 9 não encontrada.");
    }

    private void simularSaveComId(Long id) {
        when(salaRepository.save(any(Sala.class))).thenAnswer(invocacao -> {
            Sala sala = invocacao.getArgument(0);
            ReflectionTestUtils.setField(sala, "id", id);
            return sala;
        });
    }

    private Sala salvo() {
        ArgumentCaptor<Sala> captor = ArgumentCaptor.forClass(Sala.class);
        verify(salaRepository).save(captor.capture());
        return captor.getValue();
    }
}
