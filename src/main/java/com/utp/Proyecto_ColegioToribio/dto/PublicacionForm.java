package com.utp.Proyecto_ColegioToribio.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PublicacionForm(
        @NotBlank @Size(max = 150) String titulo,
        @NotBlank @Size(max = 10000) String contenido,
        @NotNull Tipo tipo) {

    public enum Tipo {
        NOTICIA, AVISO, VACANTES
    }
}
