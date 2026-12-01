package br.com.agendaexames.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.agendaexames.domain.TipoExame;
import br.com.agendaexames.dto.TipoExameRequest;
import br.com.agendaexames.dto.TipoExameResponse;
import br.com.agendaexames.exception.RecursoNaoEncontradoException;
import br.com.agendaexames.mapper.TipoExameMapper;
import br.com.agendaexames.repository.TipoExameRepository;

@Service
public class TipoExameService {

    private final TipoExameRepository tipoExameRepository;

    public TipoExameService(TipoExameRepository tipoExameRepository) {
        this.tipoExameRepository = tipoExameRepository;
    }

    @Transactional
    public TipoExameResponse cadastrar(TipoExameRequest request) {
        TipoExame tipoExame = TipoExameMapper.toEntity(request);
        return TipoExameMapper.toResponse(tipoExameRepository.save(tipoExame));
    }

    /** Carrega a entidade ou lança 404. Usado ao criar um agendamento. */
    @Transactional(readOnly = true)
    public TipoExame buscarEntidade(Long id) {
        return tipoExameRepository.findById(id)
                .orElseThrow(() -> RecursoNaoEncontradoException.tipoExame(id));
    }
}
