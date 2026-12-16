package com.org.agendamento.business.dto;

import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record JornadaRequest(
        @NotNull DayOfWeek diaSemana,
        @NotNull LocalTime inicio,
        @NotNull LocalTime fim
) {
}
