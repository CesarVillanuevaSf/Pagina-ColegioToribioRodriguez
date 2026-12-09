package com.utp.Proyecto_ColegioToribio.model;

import java.time.LocalDateTime;

public record ActividadEscolar(int id, String titulo, LocalDateTime inicio, LocalDateTime fin,
        String estado) {
}
