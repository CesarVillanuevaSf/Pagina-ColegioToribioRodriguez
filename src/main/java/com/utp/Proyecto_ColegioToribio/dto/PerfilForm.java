package com.utp.Proyecto_ColegioToribio.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PerfilForm(@NotBlank @Size(max = 100) String nombre) {
}
