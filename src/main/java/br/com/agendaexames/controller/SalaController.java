package br.com.agendaexames.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import br.com.agendaexames.dto.SalaRequest;
import br.com.agendaexames.dto.SalaResponse;
import br.com.agendaexames.service.SalaService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/salas")
public class SalaController {

    private final SalaService salaService;

    public SalaController(SalaService salaService) {
        this.salaService = salaService;
    }

    /**
     * O Location identifica o recurso criado (/salas/{id}), como pede a semântica do 201,
     * mesmo sem rota de leitura: o enunciado não pede GET para este recurso. Ver "Decisões" no README.
     */
    @PostMapping
    public ResponseEntity<SalaResponse> cadastrar(@Valid @RequestBody SalaRequest request) {
        SalaResponse response = salaService.cadastrar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }
}
