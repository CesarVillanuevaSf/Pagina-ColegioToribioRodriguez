package com.utp.Proyecto_ColegioToribio.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PerfilAcademicoRepository {

    private final JdbcTemplate jdbc;

    public PerfilAcademicoRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Alumno> alumno(String correo) {
        return jdbc.query("""
                SELECT al.codigo_alumno, al.nombres, al.apellidos, a.nivel, a.grado, a.seccion,
                       a.año_academico, f.dni, f.fecha_nacimiento, f.direccion,
                       f.nombre_apoderado, f.telefono_apoderado
                FROM alumno al
                JOIN usuario u ON u.id = al.usuario_id
                LEFT JOIN aula a ON a.id = al.aula_id
                LEFT JOIN ficha_alumno f ON f.alumno_id = al.id
                WHERE u.correo_electronico = ?
                """, (f, i) -> new Alumno(f.getString(1), f.getString(2), f.getString(3),
                f.getString(4), f.getObject(5, Integer.class), f.getString(6), f.getObject(7, Integer.class),
                f.getString(8), f.getObject(9, LocalDate.class), f.getString(10), f.getString(11), f.getString(12)),
                correo).stream().findFirst();
    }

    public Optional<Docente> docente(String correo) {
        return jdbc.query("""
                SELECT d.nombres, d.apellidos, d.dni, d.especialidad, d.correo_electronico
                FROM docente d JOIN usuario u ON u.id = d.usuario_id
                WHERE u.correo_electronico = ?
                """, (f, i) -> new Docente(f.getString(1), f.getString(2), f.getString(3),
                f.getString(4), f.getString(5)), correo).stream().findFirst();
    }

    public List<CursoAlumno> cursosAlumno(String correo, int anio) {
        return jdbc.query("""
                SELECT DISTINCT c.nombre_curso, d.nombres, d.apellidos
                FROM alumno al
                JOIN usuario u ON u.id = al.usuario_id
                JOIN aula a ON a.id = al.aula_id
                JOIN asignacion s ON s.aula_id = a.id
                JOIN curso c ON c.id = s.curso_id
                LEFT JOIN docente d ON d.id = s.docente_id
                WHERE u.correo_electronico = ? AND a.año_academico = ?
                ORDER BY c.nombre_curso, d.nombres, d.apellidos
                """, (fila, indice) -> new CursoAlumno(fila.getString(1), fila.getString(2) == null
                ? "Sin docente asignado" : fila.getString(2) + " " + fila.getString(3)), correo, anio);
    }

    public List<CursoDocente> cursosDocente(String correo, int anio) {
        return jdbc.query("""
                SELECT DISTINCT c.nombre_curso, a.nivel, a.grado, a.seccion
                FROM docente d
                JOIN usuario u ON u.id = d.usuario_id
                JOIN asignacion s ON s.docente_id = d.id
                JOIN aula a ON a.id = s.aula_id
                JOIN curso c ON c.id = s.curso_id
                WHERE u.correo_electronico = ? AND a.año_academico = ?
                ORDER BY c.nombre_curso, a.nivel, a.grado, a.seccion
                """, (f, i) -> new CursoDocente(f.getString(1), f.getString(2), f.getInt(3), f.getString(4)),
                correo, anio);
    }

    public List<Lectura> lecturas(String correo) {
        return jdbc.query("""
                SELECT l.id, l.titulo, l.autor, l.estado, MAX(q.fecha_hora)
                FROM consulta_libro q
                JOIN usuario u ON u.id = q.usuario_id
                JOIN libro_digital l ON l.id = q.libro_id
                WHERE u.correo_electronico = ?
                GROUP BY l.id, l.titulo, l.autor, l.estado
                ORDER BY MAX(q.fecha_hora) DESC, l.id
                """, (f, i) -> new Lectura(f.getInt(1), f.getString(2), f.getString(3),
                "activo".equals(f.getString(4)), f.getObject(5, LocalDateTime.class)), correo);
    }

    public record Alumno(String codigo, String nombres, String apellidos, String nivel, Integer grado,
            String seccion, Integer anio, String dni, LocalDate nacimiento, String direccion,
            String apoderado, String telefonoApoderado) {
    }

    public record Docente(String nombres, String apellidos, String dni, String especialidad, String correo) {
    }

    public record CursoAlumno(String curso, String docente) {
    }

    public record CursoDocente(String curso, String nivel, int grado, String seccion) {
    }

    public record Lectura(int id, String titulo, String autor, boolean activo, LocalDateTime ultimaConsulta) {
    }
}
