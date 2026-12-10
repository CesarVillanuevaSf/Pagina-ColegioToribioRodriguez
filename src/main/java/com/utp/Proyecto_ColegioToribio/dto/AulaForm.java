package com.utp.Proyecto_ColegioToribio.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AulaForm(
        @NotNull Nivel nivel,
        @NotNull @Min(1) @Max(7) Integer grado,
        @NotNull Seccion seccion,
        @NotNull @Min(2000) @Max(2100) Integer anio) {

    public enum Nivel {
        Primaria, Secundaria
    }

    public enum Seccion {
        A, B, C
    }
}
