package com.utp.Proyecto_ColegioToribio.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DocenteForm(
        @NotBlank @Size(max = 60) String nombres,
        @NotBlank @Size(max = 60) String apellidos,
        @NotBlank @Pattern(regexp = "[0-9]{8}", message = "El DNI debe tener ocho dígitos.") String dni,
        @NotBlank @Size(max = 100) String especialidad,
        @NotBlank @Email @Size(max = 100) String correo) {
}
