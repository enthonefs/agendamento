package com.org.agendamento.business.dto;

import java.time.LocalDateTime;

public record HorarioDisponivelResponse(
        LocalDateTime horario,
        BarbeiroResponse barbeiro
) {
}
