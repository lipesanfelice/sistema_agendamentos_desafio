package br.com.agendaexames.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.agendaexames.domain.Paciente;
import br.com.agendaexames.dto.PacienteRequest;
import br.com.agendaexames.dto.PacienteResponse;
import br.com.agendaexames.exception.ConflitoException;
import br.com.agendaexames.exception.RecursoNaoEncontradoException;
import br.com.agendaexames.mapper.PacienteMapper;
import br.com.agendaexames.repository.PacienteRepository;

@Service
public class PacienteService {

    private final PacienteRepository pacienteRepository;

    public PacienteService(PacienteRepository pacienteRepository) {
        this.pacienteRepository = pacienteRepository;
    }

    @Transactional
    public PacienteResponse cadastrar(PacienteRequest request) {
        // O mapper já normaliza o CPF: "168.995.350-09" vira "16899535009".
        Paciente paciente = PacienteMapper.toEntity(request);

        // A unicidade é sobre os números: a máscara não faz de um CPF outro CPF.
        // A uk_paciente_cpf do banco continua como rede de segurança para cadastros simultâneos.
        if (pacienteRepository.existsByCpf(paciente.getCpf())) {
            throw new ConflitoException("CPF_DUPLICADO", "Já existe paciente com este CPF.");
        }

        return PacienteMapper.toResponse(pacienteRepository.save(paciente));
    }

    @Transactional(readOnly = true)
    public PacienteResponse buscarPorId(Long id) {
        return PacienteMapper.toResponse(buscarEntidade(id));
    }

    /** Carrega a entidade ou lança 404. Usado também por outros services (ex.: ao criar um agendamento). */
    @Transactional(readOnly = true)
    public Paciente buscarEntidade(Long id) {
        return pacienteRepository.findById(id)
                .orElseThrow(() -> RecursoNaoEncontradoException.paciente(id));
    }
}
