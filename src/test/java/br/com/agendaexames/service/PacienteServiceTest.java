package br.com.agendaexames.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import br.com.agendaexames.domain.Paciente;
import br.com.agendaexames.dto.PacienteRequest;
import br.com.agendaexames.dto.PacienteResponse;
import br.com.agendaexames.exception.ConflitoException;
import br.com.agendaexames.exception.RecursoNaoEncontradoException;
import br.com.agendaexames.repository.PacienteRepository;

@ExtendWith(MockitoExtension.class)
class PacienteServiceTest {

    @Mock
    private PacienteRepository pacienteRepository;

    @InjectMocks
    private PacienteService pacienteService;

    @Test
    void cadastrarGravaOCpfSoComNumeros() {
        var request = new PacienteRequest("  Elisa Martins Costa ", "905.127.386-02", LocalDate.of(1990, 5, 5),
                "(11) 90000-0005", "");
        when(pacienteRepository.existsByCpf("90512738602")).thenReturn(false);
        when(pacienteRepository.save(any(Paciente.class))).thenAnswer(invocacao -> {
            Paciente salvo = invocacao.getArgument(0);
            ReflectionTestUtils.setField(salvo, "id", 5L); // simula o id gerado pelo banco
            return salvo;
        });

        PacienteResponse response = pacienteService.cadastrar(request);

        ArgumentCaptor<Paciente> captor = ArgumentCaptor.forClass(Paciente.class);
        verify(pacienteRepository).save(captor.capture());
        Paciente salvo = captor.getValue();
        assertThat(salvo.getCpf()).isEqualTo("90512738602");
        assertThat(salvo.getNome()).isEqualTo("Elisa Martins Costa");
        assertThat(salvo.getTelefone()).isEqualTo("(11) 90000-0005");
        assertThat(salvo.getEmail()).isNull();

        assertThat(response).isEqualTo(new PacienteResponse(5L, "Elisa Martins Costa", "90512738602",
                LocalDate.of(1990, 5, 5), "(11) 90000-0005", null));
    }

    @Test
    void recusaCpfDuplicadoMesmoComMascara() {
        // Cenário 7: o CPF do Bruno (16899535009) enviado com máscara.
        var request = new PacienteRequest("Elisa Martins Costa", "168.995.350-09", LocalDate.of(1990, 5, 5), null, null);
        when(pacienteRepository.existsByCpf("16899535009")).thenReturn(true);

        assertThatThrownBy(() -> pacienteService.cadastrar(request))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Já existe paciente com este CPF.")
                .extracting("codigo").isEqualTo("CPF_DUPLICADO");
        verify(pacienteRepository, never()).save(any());
    }

    @Test
    void buscarPorIdDevolveOPaciente() {
        var paciente = new Paciente("Ana Paula Rocha", "52998224725", LocalDate.of(1988, 3, 14),
                "(11) 90000-0001", "ana.rocha@exemplo.com");
        ReflectionTestUtils.setField(paciente, "id", 1L);
        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));

        PacienteResponse response = pacienteService.buscarPorId(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.nome()).isEqualTo("Ana Paula Rocha");
        assertThat(response.cpf()).isEqualTo("52998224725");
    }

    @Test
    void buscarPorIdInexistenteLanca404() {
        when(pacienteRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> pacienteService.buscarPorId(99L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Paciente 99 não encontrado.");
    }
}
