package com.utp.Proyecto_ColegioToribio.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RegistroAsistenciaRepository {

    private static final String ASIGNACIONES = """
            FROM asignacion s
            JOIN curso c ON c.id = s.curso_id
            JOIN aula a ON a.id = s.aula_id
            LEFT JOIN docente d ON d.id = s.docente_id
            LEFT JOIN usuario u ON u.id = d.usuario_id
            """;

    private final JdbcTemplate jdbc;

    public RegistroAsistenciaRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Asignacion> asignaciones(String correo, boolean administrador) {
        return jdbc.query("""
                SELECT s.id, c.nombre_curso, a.grado, a.seccion
                """ + ASIGNACIONES + """
                WHERE ? = TRUE OR u.correo_electronico = ?
                ORDER BY c.nombre_curso, a.grado, a.seccion, s.id
                """, (fila, indice) -> new Asignacion(fila.getInt(1), fila.getString(2),
                fila.getInt(3), fila.getString(4)), administrador, correo);
    }

    public boolean registrar(int asignacion, String estado, LocalDateTime momento, String correo,
            boolean administrador) {
        return jdbc.update("""
                INSERT INTO registro_asistencia (asignacion_id, fecha, hora_registro, estado_asistencia)
                SELECT s.id, ?, ?, ?
                """ + ASIGNACIONES + """
                WHERE s.id = ? AND (? = TRUE OR u.correo_electronico = ?)
                """, momento.toLocalDate(), momento.toLocalTime(), estado, asignacion, administrador, correo) == 1;
    }

    public record Asignacion(int id, String curso, int grado, String seccion) {
    }
}
