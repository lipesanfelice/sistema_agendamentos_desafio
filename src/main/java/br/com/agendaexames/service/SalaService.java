package br.com.agendaexames.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.agendaexames.domain.Sala;
import br.com.agendaexames.dto.SalaRequest;
import br.com.agendaexames.dto.SalaResponse;
import br.com.agendaexames.exception.ConflitoException;
import br.com.agendaexames.exception.RecursoNaoEncontradoException;
import br.com.agendaexames.mapper.SalaMapper;
import br.com.agendaexames.repository.SalaRepository;

@Service
public class SalaService {

    private final SalaRepository salaRepository;

    public SalaService(SalaRepository salaRepository) {
        this.salaRepository = salaRepository;
    }

    @Transactional
    public SalaResponse cadastrar(SalaRequest request) {
        // A entidade já tira os espaços das pontas do nome e aplica ativa = true se omitida.
        Sala sala = SalaMapper.toEntity(request);

        // O índice único uk_sala_nome (em lower(nome)) continua como rede de segurança para cadastros simultâneos.
        if (salaRepository.existsByNomeIgnoreCase(sala.getNome())) {
            throw new ConflitoException("SALA_DUPLICADA", "Já existe sala com o nome '" + sala.getNome() + "'.");
        }

        return SalaMapper.toResponse(salaRepository.save(sala));
    }

    /** Carrega a entidade ou lança 404. Usado ao criar um agendamento. */
    @Transactional(readOnly = true)
    public Sala buscarEntidade(Long id) {
        return salaRepository.findById(id)
                .orElseThrow(() -> RecursoNaoEncontradoException.sala(id));
    }
}
