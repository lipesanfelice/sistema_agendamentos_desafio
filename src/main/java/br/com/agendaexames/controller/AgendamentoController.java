package br.com.agendaexames.controller;

import java.net.URI;
import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import br.com.agendaexames.dto.AgendamentoRequest;
import br.com.agendaexames.dto.AgendamentoResponse;
import br.com.agendaexames.domain.StatusAgendamento;
import br.com.agendaexames.dto.AlterarStatusRequest;
import br.com.agendaexames.dto.PaginaResponse;
import br.com.agendaexames.service.AgendamentoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/agendamentos")
public class AgendamentoController {

    private final AgendamentoService agendamentoService;

    public AgendamentoController(AgendamentoService agendamentoService) {
        this.agendamentoService = agendamentoService;
    }

    /** O Location identifica o agendamento criado, mesmo sem rota de leitura por id (ver "Decisões" no README). */
    @PostMapping
    public ResponseEntity<AgendamentoResponse> criar(@Valid @RequestBody AgendamentoRequest request) {
        AgendamentoResponse response = agendamentoService.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    /** Devolve o agendamento completo (inclui o id e o status, como no exemplo do enunciado). */
    @PatchMapping("/{id}/status")
    public AgendamentoResponse alterarStatus(@PathVariable Long id, @Valid @RequestBody AlterarStatusRequest request) {
        return agendamentoService.alterarStatus(id, request);
    }

    /**
     * Agenda do dia. Não recebemos um Pageable direto porque ele aceitaria "sort" do cliente, e a ordenação
     * (início, depois id) é regra fixa. As anotações @Min/@Max são validadas pelo próprio Spring MVC
     * (validação de métodos nativa do Spring 6.1+), sem precisar de @Validated na classe.
     */
    @GetMapping
    public PaginaResponse<AgendamentoResponse> listarAgendaDoDia(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
            @RequestParam(required = false) Long salaId,
            @RequestParam(required = false) StatusAgendamento status,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "A página deve ser maior ou igual a 0.") int page,
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "O tamanho da página deve ser no mínimo 1.")
            @Max(value = 100, message = "O tamanho da página deve ser no máximo 100.") int size) {
        return agendamentoService.listarAgendaDoDia(data, salaId, status, page, size);
    }
}
