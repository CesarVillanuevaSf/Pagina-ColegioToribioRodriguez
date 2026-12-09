package com.utp.Proyecto_ColegioToribio.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LibroForm(
        @NotBlank @Size(max = 150) String titulo,
        @NotBlank @Size(max = 100) String autor,
        @NotBlank @Size(max = 100) String editorial,
        @NotNull @Min(1) @Max(9999) Integer publicacion,
        @NotBlank @Size(max = 255) String referencia) {
}
