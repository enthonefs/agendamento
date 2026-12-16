package com.org.agendamento.business.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record BloqueioAgendaRequest(
        @NotNull LocalDateTime inicio,
        @NotNull @Future LocalDateTime fim,
        String motivo
) {
}
