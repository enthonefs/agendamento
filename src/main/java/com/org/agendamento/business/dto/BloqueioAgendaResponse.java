package com.org.agendamento.business.dto;

import com.org.agendamento.infrastructure.entity.BloqueioAgenda;

import java.time.LocalDateTime;

public record BloqueioAgendaResponse(
        Long id,
        LocalDateTime inicio,
        LocalDateTime fim,
        String motivo
) {
    public static BloqueioAgendaResponse from(BloqueioAgenda bloqueio) {
        return new BloqueioAgendaResponse(
                bloqueio.getId(), bloqueio.getInicio(), bloqueio.getFim(), bloqueio.getMotivo()
        );
    }
}
