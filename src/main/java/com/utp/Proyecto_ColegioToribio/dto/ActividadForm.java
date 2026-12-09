package com.utp.Proyecto_ColegioToribio.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ActividadForm(
        @NotBlank @Size(max = 120) String titulo,
        @NotNull LocalDateTime inicio,
        @NotNull LocalDateTime fin) {
}
