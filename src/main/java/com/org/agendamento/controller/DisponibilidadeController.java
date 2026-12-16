package com.org.agendamento.controller;

import com.org.agendamento.business.DisponibilidadeService;
import com.org.agendamento.business.dto.HorarioDisponivelResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/disponibilidade")
public class DisponibilidadeController {

    private final DisponibilidadeService service;

    @GetMapping
    public ResponseEntity<List<HorarioDisponivelResponse>> consultar(
            @RequestParam Long servicoId,
            @RequestParam(required = false) Long barbeiroId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data
    ) {
        return ResponseEntity.ok(service.consultar(servicoId, barbeiroId, data));
    }
}
