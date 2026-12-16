package com.org.agendamento.business.dto;

import com.org.agendamento.infrastructure.entity.PerfilUsuario;
import jakarta.validation.constraints.NotNull;

public record PerfilRequest(@NotNull PerfilUsuario perfil) {
}
