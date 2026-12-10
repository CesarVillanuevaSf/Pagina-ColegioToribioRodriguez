package com.utp.Proyecto_ColegioToribio.repository;

import java.time.LocalDate;
import java.util.List;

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

    public List<AsistenciaSeccion> asistenciaPorSeccion(LocalDate fecha) {
        return jdbc.query("""
                SELECT a.nivel, a.grado, a.seccion, COUNT(DISTINCT al.id) AS matriculados,
                       COUNT(DISTINCT CASE WHEN marca.alumno_id IS NOT NULL THEN al.id END) AS registrados,
                       COUNT(DISTINCT CASE WHEN marca.estado IN ('presente', 'tarde') THEN al.id END) AS asistieron
                FROM aula a
                LEFT JOIN alumno al ON al.aula_id = a.id
                LEFT JOIN (
                    SELECT s.aula_id, d.alumno_id, d.estado_asistencia AS estado
                    FROM registro_asistencia r
                    JOIN asignacion s ON s.id = r.asignacion_id
                    JOIN detalle_asistencia d ON d.registro_id = r.id
                    WHERE r.fecha = ? AND r.individual = TRUE
                ) marca ON marca.aula_id = a.id AND marca.alumno_id = al.id
                WHERE a.año_academico = ?
                GROUP BY a.nivel, a.grado, a.seccion
                ORDER BY a.nivel, a.grado, a.seccion
                """, (fila, numero) -> new AsistenciaSeccion(fila.getString("nivel"), fila.getInt("grado"),
                fila.getString("seccion"), fila.getLong("matriculados"), fila.getLong("registrados"),
                fila.getLong("asistieron")), fecha, fecha.getYear());
    }

    public record AsistenciaSeccion(String nivel, int grado, String seccion,
            long matriculados, long registrados, long asistieron) {
    }

    public record Indicadores(long alumnos, long docentes, long libros, long asistencias) {
    }
}
