package com.utp.Proyecto_ColegioToribio.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AsignacionCursoForm(
        @NotBlank @Size(max = 100) String curso,
        @NotNull @Positive Integer docente,
        @Valid @NotNull AulaForm aula) {
}
