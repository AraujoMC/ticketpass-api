package com.ticketpass.evento;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Endpoints REST para gestão de eventos, viagens e tipos de bilhete.
 */
@RestController
@RequestMapping("/api/eventos")
@Tag(name = "Eventos", description = "Criação, listagem, atualização, cancelamento e tipos de bilhete")
public class EventoController {

    private final EventoService eventoService;

    public EventoController(EventoService eventoService) {
        this.eventoService = eventoService;
    }

    @PostMapping
    @Operation(summary = "Criar evento ou viagem")
    public ResponseEntity<EventoResponse> criar(@Valid @RequestBody EventoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(eventoService.criar(request));
    }

    @GetMapping
    @Operation(summary = "Listar eventos com paginação e filtros opcionais")
    public ResponseEntity<Page<EventoResponse>> listar(
            @RequestParam(required = false) TipoEvento tipo,
            @RequestParam(required = false) EstadoEvento estado,
            @PageableDefault(size = 20, sort = "dataHora") Pageable pageable
    ) {
        return ResponseEntity.ok(eventoService.listar(tipo, estado, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obter detalhes de um evento")
    public ResponseEntity<EventoResponse> obterPorId(@PathVariable Long id) {
        return ResponseEntity.ok(eventoService.obterPorId(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar dados de um evento")
    public ResponseEntity<EventoResponse> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody EventoRequest request
    ) {
        return ResponseEntity.ok(eventoService.atualizar(id, request));
    }

    @PatchMapping("/{id}/cancelar")
    @Operation(summary = "Cancelar um evento")
    public ResponseEntity<EventoResponse> cancelar(@PathVariable Long id) {
        return ResponseEntity.ok(eventoService.cancelar(id));
    }

    @PostMapping("/{id}/tipos-bilhete")
    @Operation(summary = "Adicionar um tipo de bilhete ao evento")
    public ResponseEntity<TipoBilheteResponse> adicionarTipoBilhete(
            @PathVariable Long id,
            @Valid @RequestBody TipoBilheteRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(eventoService.adicionarTipoBilhete(id, request));
    }

    @GetMapping("/{id}/tipos-bilhete")
    @Operation(summary = "Listar tipos de bilhete de um evento")
    public ResponseEntity<List<TipoBilheteResponse>> listarTiposBilhete(@PathVariable Long id) {
        return ResponseEntity.ok(eventoService.listarTiposBilhete(id));
    }
}
