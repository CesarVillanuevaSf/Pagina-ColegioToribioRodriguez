package com.utp.Proyecto_ColegioToribio.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class IndicadoresEscolaresRepository {

    private final JdbcTemplate jdbc;

    public IndicadoresEscolaresRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Indicadores consultar() {
        return jdbc.queryForObject("""
                SELECT (SELECT COUNT(*) FROM alumno) AS alumnos,
                       (SELECT COUNT(*) FROM docente) AS docentes,
                       (SELECT COUNT(*) FROM libro_digital WHERE estado = 'activo') AS libros,
                       (SELECT COUNT(*) FROM registro_asistencia) AS asistencias
                """, (fila, numero) -> new Indicadores(fila.getLong("alumnos"),
                fila.getLong("docentes"), fila.getLong("libros"), fila.getLong("asistencias")));
    }

    public record Indicadores(long alumnos, long docentes, long libros, long asistencias) {
    }
}
