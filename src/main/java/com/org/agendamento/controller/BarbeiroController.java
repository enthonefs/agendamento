package com.org.agendamento.controller;

import com.org.agendamento.business.BarbeiroService;
import com.org.agendamento.business.BarbeiroAgendaService;
import com.org.agendamento.business.dto.BloqueioAgendaRequest;
import com.org.agendamento.business.dto.BloqueioAgendaResponse;
import com.org.agendamento.business.dto.BarbeiroRequest;
import com.org.agendamento.business.dto.BarbeiroResponse;
import com.org.agendamento.business.dto.JornadaRequest;
import com.org.agendamento.business.dto.JornadaResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/barbeiro")
@RequiredArgsConstructor
public class BarbeiroController {

    private final BarbeiroService service;
    private final BarbeiroAgendaService agendaService;

    @GetMapping
    public ResponseEntity<Page<BarbeiroResponse>> buscarTodos(Pageable pageable) {
        return ResponseEntity.ok(service.buscarTodos(pageable).map(BarbeiroResponse::from));
    }

    @GetMapping("/ativos")
    public ResponseEntity<List<BarbeiroResponse>> buscarAtivos() {
        return ResponseEntity.ok(service.buscarAtivos().stream().map(BarbeiroResponse::from).toList());
    }

    @PostMapping
    public ResponseEntity<BarbeiroResponse> criar(@Valid @RequestBody BarbeiroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(BarbeiroResponse.from(service.criar(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<BarbeiroResponse> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody BarbeiroRequest request
    ) {
        return ResponseEntity.ok(BarbeiroResponse.from(service.atualizar(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletar(@PathVariable Long id) {
        service.deletar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/jornada")
    public ResponseEntity<List<JornadaResponse>> listarJornada(@PathVariable Long id) {
        return ResponseEntity.ok(agendaService.listarJornadas(id).stream().map(JornadaResponse::from).toList());
    }

    @PostMapping("/{id}/jornada")
    public ResponseEntity<JornadaResponse> adicionarJornada(
            @PathVariable Long id,
            @Valid @RequestBody JornadaRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(JornadaResponse.from(agendaService.adicionarJornada(id, request)));
    }

    @DeleteMapping("/{id}/jornada/{jornadaId}")
    public ResponseEntity<Void> removerJornada(@PathVariable Long id, @PathVariable Long jornadaId) {
        agendaService.removerJornada(id, jornadaId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/bloqueios")
    public ResponseEntity<List<BloqueioAgendaResponse>> listarBloqueios(@PathVariable Long id) {
        return ResponseEntity.ok(agendaService.listarBloqueios(id).stream().map(BloqueioAgendaResponse::from).toList());
    }

    @PostMapping("/{id}/bloqueios")
    public ResponseEntity<BloqueioAgendaResponse> adicionarBloqueio(
            @PathVariable Long id,
            @Valid @RequestBody BloqueioAgendaRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BloqueioAgendaResponse.from(agendaService.adicionarBloqueio(id, request)));
    }

    @DeleteMapping("/{id}/bloqueios/{bloqueioId}")
    public ResponseEntity<Void> removerBloqueio(@PathVariable Long id, @PathVariable Long bloqueioId) {
        agendaService.removerBloqueio(id, bloqueioId);
        return ResponseEntity.noContent().build();
    }
}
