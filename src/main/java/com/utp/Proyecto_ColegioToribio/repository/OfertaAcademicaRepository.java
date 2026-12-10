package com.utp.Proyecto_ColegioToribio.repository;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import com.utp.Proyecto_ColegioToribio.dto.AulaForm;
import com.utp.Proyecto_ColegioToribio.dto.MatriculaForm;

@Repository
public class OfertaAcademicaRepository {

    private static final String MATRICULAS = """
            SELECT al.id, al.codigo_alumno, al.nombres, al.apellidos, a.nivel, a.grado, a.seccion, a.año_academico
            FROM alumno al LEFT JOIN aula a ON a.id = al.aula_id
            """;
    private final JdbcTemplate jdbc;

    public OfertaAcademicaRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Matricula> matriculas() {
        return jdbc.query(MATRICULAS + " ORDER BY al.apellidos, al.nombres, al.id",
                (f, i) -> new Matricula(f.getInt(1), f.getString(2), f.getString(3), f.getString(4),
                        f.getString(5), f.getObject(6, Integer.class), f.getString(7),
                        f.getObject(8, Integer.class)));
    }

    public Optional<MatriculaForm> matricula(int id, AulaForm valoresIniciales) {
        return jdbc.query(MATRICULAS + " WHERE al.id = ?", (f, i) -> {
            String nivel = f.getString(5);
            AulaForm aula = nivel == null ? valoresIniciales : new AulaForm(
                    leerNivel(nivel), f.getInt(6), leerSeccion(f.getString(7)), f.getInt(8));
            return new MatriculaForm(f.getString(2), f.getString(3), f.getString(4), aula);
        }, id).stream().findFirst();
    }

    private AulaForm.Nivel leerNivel(String nivel) {
        return switch (nivel.strip().toUpperCase(Locale.ROOT)) {
            case "PRIMARIA" -> AulaForm.Nivel.Primaria;
            case "SECUNDARIA" -> AulaForm.Nivel.Secundaria;
            default -> null;
        };
    }

    private AulaForm.Seccion leerSeccion(String seccion) {
        return switch (seccion.strip().toUpperCase(Locale.ROOT)) {
            case "A" -> AulaForm.Seccion.A;
            case "B" -> AulaForm.Seccion.B;
            case "C" -> AulaForm.Seccion.C;
            default -> null;
        };
    }

    public List<Asignacion> asignaciones() {
        return jdbc.query("""
                SELECT c.nombre_curso, d.nombres, d.apellidos, a.nivel, a.grado, a.seccion, a.año_academico
                FROM asignacion s
                JOIN curso c ON c.id = s.curso_id
                JOIN aula a ON a.id = s.aula_id
                LEFT JOIN docente d ON d.id = s.docente_id
                ORDER BY a.año_academico DESC, a.nivel, a.grado, a.seccion, c.nombre_curso, s.id
                """, (f, i) -> new Asignacion(f.getString(1),
                f.getString(2) == null ? "Sin docente" : f.getString(2) + " " + f.getString(3),
                f.getString(4), f.getInt(5), f.getString(6), f.getInt(7)));
    }

    public List<String> cursos() {
        return jdbc.queryForList("SELECT nombre_curso FROM curso ORDER BY nombre_curso", String.class);
    }

    public int aula(AulaForm aula) {
        var ids = jdbc.queryForList("""
                SELECT id FROM aula
                WHERE UPPER(nivel) = UPPER(?) AND grado = ? AND UPPER(seccion) = ? AND año_academico = ?
                ORDER BY id FOR UPDATE
                """, Integer.class, aula.nivel().name(), aula.grado(), aula.seccion().name(), aula.anio());
        if (ids.size() > 1) {
            throw new IllegalArgumentException("Hay aulas duplicadas para esa sección y año. Revisa sus registros antes de continuar.");
        }
        return ids.isEmpty() ? insertar("""
                INSERT INTO aula (nivel, grado, seccion, año_academico) VALUES (?, ?, ?, ?)
                """, aula.nivel().name(), aula.grado(), aula.seccion().name(), aula.anio()) : ids.getFirst();
    }

    public int curso(String nombre) {
        var ids = jdbc.queryForList("SELECT id FROM curso WHERE nombre_curso = ? FOR UPDATE", Integer.class, nombre);
        return ids.isEmpty() ? insertar("INSERT INTO curso (nombre_curso) VALUES (?)", nombre) : ids.getFirst();
    }

    public boolean asignar(int curso, int docente, int aula) {
        var existente = jdbc.queryForList("""
                SELECT id FROM asignacion WHERE curso_id = ? AND aula_id = ? FOR UPDATE
                """, Integer.class, curso, aula);
        if (!existente.isEmpty()) {
            return false;
        }
        jdbc.update("INSERT INTO asignacion (curso_id, docente_id, aula_id) VALUES (?, ?, ?)", curso, docente, aula);
        return true;
    }

    public void registrar(MatriculaForm alumno, int aula) {
        jdbc.update("INSERT INTO alumno (codigo_alumno, nombres, apellidos, aula_id) VALUES (?, ?, ?, ?)",
                alumno.codigo().strip(), alumno.nombres().strip(), alumno.apellidos().strip(), aula);
    }

    public void actualizar(int id, MatriculaForm alumno, int aula) {
        jdbc.update("UPDATE alumno SET codigo_alumno = ?, nombres = ?, apellidos = ?, aula_id = ? WHERE id = ?",
                alumno.codigo().strip(), alumno.nombres().strip(), alumno.apellidos().strip(), aula, id);
    }

    private int insertar(String sql, Object... valores) {
        var clave = new GeneratedKeyHolder();
        jdbc.update(conexion -> {
            var sentencia = conexion.prepareStatement(sql, new String[] { "id" });
            for (int i = 0; i < valores.length; i++) {
                sentencia.setObject(i + 1, valores[i]);
            }
            return sentencia;
        }, clave);
        return Objects.requireNonNull(clave.getKey()).intValue();
    }

    public record Matricula(int id, String codigo, String nombres, String apellidos, String nivel,
            Integer grado, String seccion, Integer anio) {
    }

    public record Asignacion(String curso, String docente, String nivel, int grado, String seccion, int anio) {
    }
}
