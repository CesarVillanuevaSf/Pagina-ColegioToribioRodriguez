package com.utp.Proyecto_ColegioToribio.repository;

import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class AsistenciaAcademicaRepository {
    private static final String ASIGNACIONES = """
            FROM asignacion s JOIN docente d ON d.id=s.docente_id
            JOIN usuario u ON u.id=d.usuario_id JOIN aula a ON a.id=s.aula_id
            JOIN curso c ON c.id=s.curso_id
            """;
    private static final String HISTORIAL = """
            FROM registro_asistencia r JOIN asignacion s ON s.id=r.asignacion_id
            JOIN aula a ON a.id=s.aula_id JOIN curso c ON c.id=s.curso_id
            LEFT JOIN docente d ON d.id=s.docente_id LEFT JOIN usuario ud ON ud.id=d.usuario_id
            LEFT JOIN detalle_asistencia de ON de.registro_id=r.id
            LEFT JOIN alumno al ON al.id=de.alumno_id LEFT JOIN usuario ua ON ua.id=al.usuario_id
            WHERE (?='GLOBAL' OR (?='DOCENTE' AND ud.correo_electronico=?)
                OR (?='ALUMNO' AND ua.correo_electronico=?))
            AND (? IS NULL OR c.id=?) AND (? IS NULL OR a.id=?)
            AND (? IS NULL OR r.fecha>=?) AND (? IS NULL OR r.fecha<=?)
            AND (? IS NULL OR a.nivel=?) AND (? IS NULL OR a.grado=?) AND (? IS NULL OR a.seccion=?)
            """;

    private final JdbcTemplate jdbc;

    public AsistenciaAcademicaRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Asignacion> asignaciones(String correo) {
        return jdbc.query("""
                SELECT s.id, s.aula_id, a.nivel, a.grado, a.seccion, a.año_academico, c.nombre_curso
                """ + ASIGNACIONES + """
                WHERE u.correo_electronico=? ORDER BY a.año_academico DESC, c.nombre_curso, a.grado, a.seccion
                """, (rs, i) -> new Asignacion(rs.getInt(1), rs.getInt(2), rs.getString(3),
                rs.getInt(4), rs.getString(5), rs.getInt(6), rs.getString(7)), correo);
    }

    public List<Fila> alumnos(int aula) {
        return jdbc.query("""
                SELECT id, codigo_alumno, nombres, apellidos FROM alumno WHERE aula_id=?
                ORDER BY apellidos,nombres,id
                """, (rs, i) -> new Fila(rs.getInt(1), rs.getString(2),
                rs.getString(4) + ", " + rs.getString(3), "presente", ""), aula);
    }

    public void bloquearAsignacion(int id) {
        jdbc.queryForList("SELECT id FROM asignacion WHERE id=? FOR UPDATE", Integer.class, id);
    }

    public Optional<Jornada> jornada(int asignacion, LocalDate fecha, boolean bloquear) {
        return jdbc.query("""
                SELECT id, individual FROM registro_asistencia
                WHERE asignacion_id=? AND fecha=? ORDER BY individual DESC, id LIMIT 1
                """ + (bloquear ? " FOR UPDATE" : ""), (rs, i) -> new Jornada(rs.getInt(1), rs.getBoolean(2)),
                asignacion, fecha).stream().findFirst();
    }

    public List<Fila> detalle(int registro) {
        return jdbc.query("""
                SELECT al.id, al.codigo_alumno, al.apellidos, al.nombres, de.estado_asistencia, de.observaciones
                FROM detalle_asistencia de JOIN alumno al ON al.id=de.alumno_id
                WHERE de.registro_id=? ORDER BY al.apellidos,al.nombres,al.id
                """, (rs, i) -> new Fila(rs.getInt(1), rs.getString(2),
                rs.getString(3) + ", " + rs.getString(4), rs.getString(5), rs.getString(6)), registro);
    }

    public int crear(int asignacion, LocalDate fecha, LocalDateTime ahora) {
        var clave = new GeneratedKeyHolder();
        jdbc.update(con -> {
            var ps = con.prepareStatement("""
                    INSERT INTO registro_asistencia (asignacion_id,fecha,hora_registro,individual)
                    VALUES (?,?,?,TRUE)
                    """, Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, asignacion);
            ps.setObject(2, fecha);
            ps.setObject(3, ahora.toLocalTime().withNano(0));
            return ps;
        }, clave);
        return java.util.Objects.requireNonNull(clave.getKey()).intValue();
    }

    public void guardarDetalle(int jornada, List<Cambio> cambios, boolean editar) {
        String sql = editar ? """
                UPDATE detalle_asistencia SET estado_asistencia=?,observaciones=?
                WHERE registro_id=? AND alumno_id=?
                """ : """
                INSERT INTO detalle_asistencia(estado_asistencia,observaciones,registro_id,alumno_id)
                VALUES (?,?,?,?)
                """;
        jdbc.batchUpdate(sql, cambios.stream()
                .map(c -> new Object[]{c.estado(), c.observacion(), jornada, c.alumno()}).toList());
    }

    public List<Historial> historial(String alcance, String correo, Filtro f, int inicio, int limite) {
        var args = new java.util.ArrayList<>(java.util.Arrays.asList(parametros(alcance, correo, f)));
        args.add(limite);
        args.add(inicio);
        return jdbc.query("""
                SELECT r.fecha,c.nombre_curso,a.nivel,a.grado,a.seccion,
                    CONCAT(al.apellidos, ', ', al.nombres),
                    COALESCE(de.estado_asistencia,r.estado_asistencia),de.observaciones
                """ + HISTORIAL + """
                ORDER BY r.fecha DESC,r.id DESC,de.id LIMIT ? OFFSET ?
                """, (rs, i) -> new Historial(rs.getObject(1, LocalDate.class), rs.getString(2),
                rs.getString(3), rs.getInt(4), rs.getString(5), rs.getString(6),
                rs.getString(7), rs.getString(8)), args.toArray());
    }

    public List<Total> totales(String alcance, String correo, Filtro f) {
        return jdbc.query("""
                SELECT de.estado_asistencia,COUNT(*) AS cantidad
                """ + HISTORIAL + " AND de.id IS NOT NULL GROUP BY de.estado_asistencia",
                (rs, i) -> new Total(rs.getString(1), rs.getLong(2)), parametros(alcance, correo, f));
    }

    public List<Consolidado> consolidado(Filtro f) {
        return jdbc.query("""
                SELECT a.nivel,a.grado,a.seccion,c.nombre_curso,de.estado_asistencia,COUNT(*)
                """ + HISTORIAL + """
                 AND de.id IS NOT NULL
                GROUP BY a.nivel,a.grado,a.seccion,c.nombre_curso,de.estado_asistencia
                ORDER BY a.nivel,a.grado,a.seccion,c.nombre_curso,de.estado_asistencia
                """, (rs, i) -> new Consolidado(rs.getString(1),rs.getInt(2),rs.getString(3),
                rs.getString(4),rs.getString(5),rs.getLong(6)), parametros("GLOBAL", "", f));
    }

    public List<Opcion> cursos() {
        return jdbc.query("SELECT id,nombre_curso FROM curso ORDER BY nombre_curso",
                (rs, i) -> new Opcion(rs.getInt(1),rs.getString(2)));
    }

    public void auditar(String actor, String accion, int referencia) {
        jdbc.update("INSERT INTO auditoria_escolar(actor,accion,referencia) VALUES (?,?,?)", actor, accion, referencia);
    }

    private Object[] parametros(String alcance, String correo, Filtro f) {
        return new Object[]{alcance, alcance, correo, alcance, correo, f.curso, f.curso, f.aula, f.aula,
                f.desde, f.desde, f.hasta, f.hasta, f.nivel, f.nivel, f.grado, f.grado, f.seccion, f.seccion};
    }

    public record Asignacion(int id, int aula, String nivel, int grado, String seccion, int anio, String curso) {}
    public record Fila(int alumno, String codigo, String nombre, String estado, String observacion) {}
    public record Cambio(int alumno, String estado, String observacion) {}
    public record Jornada(int id, boolean individual) {}
    public record Historial(LocalDate fecha, String curso, String nivel, int grado, String seccion,
                            String alumno, String estado, String observacion) {}
    public record Opcion(int id, String nombre) {}
    public record Total(String estado, long cantidad) {}
    public record Consolidado(String nivel, int grado, String seccion, String curso, String estado, long cantidad) {}
    public record Filtro(Integer curso, Integer aula,
            @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
            LocalDate desde,
            @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
            LocalDate hasta, String nivel, Integer grado, String seccion) {
        public boolean fechasValidas() {
            return desde == null || hasta == null || !desde.isAfter(hasta);
        }
    }
}
