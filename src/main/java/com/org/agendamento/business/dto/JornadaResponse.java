package com.org.agendamento.business.dto;

import com.org.agendamento.infrastructure.entity.JornadaBarbeiro;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record JornadaResponse(
        Long id,
        DayOfWeek diaSemana,
        LocalTime inicio,
        LocalTime fim
) {
    public static JornadaResponse from(JornadaBarbeiro jornada) {
        return new JornadaResponse(jornada.getId(), jornada.getDiaSemana(), jornada.getInicio(), jornada.getFim());
    }
}
