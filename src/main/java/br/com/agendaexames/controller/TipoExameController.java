package br.com.agendaexames.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import br.com.agendaexames.dto.TipoExameRequest;
import br.com.agendaexames.dto.TipoExameResponse;
import br.com.agendaexames.service.TipoExameService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/tipos-exame")
public class TipoExameController {

    private final TipoExameService tipoExameService;

    public TipoExameController(TipoExameService tipoExameService) {
        this.tipoExameService = tipoExameService;
    }

    /**
     * O Location identifica o recurso criado (/tipos-exame/{id}), como pede a semântica do 201,
     * mesmo sem rota de leitura: o enunciado não pede GET para este recurso. Ver "Decisões" no README.
     */
    @PostMapping
    public ResponseEntity<TipoExameResponse> cadastrar(@Valid @RequestBody TipoExameRequest request) {
        TipoExameResponse response = tipoExameService.cadastrar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }
}
