package com.utp.Proyecto_ColegioToribio.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MatriculaForm(
        @NotBlank @Size(max = 20) String codigo,
        @NotBlank @Size(max = 100) String nombres,
        @NotBlank @Size(max = 100) String apellidos,
        @Valid @NotNull AulaForm aula) {
}
