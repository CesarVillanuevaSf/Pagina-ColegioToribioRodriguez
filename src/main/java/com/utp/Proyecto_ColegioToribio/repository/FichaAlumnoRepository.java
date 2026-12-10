package com.utp.Proyecto_ColegioToribio.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class FichaAlumnoRepository {
    private static final String ES_DOCENTE_DE_AULA = """
            EXISTS (SELECT 1 FROM asignacion s JOIN docente d ON d.id=s.docente_id
            JOIN usuario u ON u.id=d.usuario_id
            WHERE s.aula_id=al.aula_id AND u.correo_electronico=?)
            """;
    private final JdbcTemplate jdbc;

    public FichaAlumnoRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Alumno> buscar(String correo, Integer aula, String busqueda, int inicio, int limite) {
        String patron = "%" + busqueda.replace("!","!!").replace("%","!%").replace("_","!_") + "%";
        return jdbc.query("""
                SELECT al.id,al.codigo_alumno,al.nombres,al.apellidos FROM alumno al WHERE
                """ + ES_DOCENTE_DE_AULA + """
                 AND (? IS NULL OR al.aula_id=?)
                 AND (al.codigo_alumno LIKE ? ESCAPE '!' OR al.apellidos LIKE ? ESCAPE '!')
                ORDER BY al.apellidos,al.nombres,al.id LIMIT ? OFFSET ?
                """, (rs,i) -> new Alumno(rs.getInt(1),rs.getString(2),rs.getString(3),rs.getString(4)),
                correo,aula,aula,patron,patron,limite,inicio);
    }

    public Optional<Ficha> ficha(String correo, int id) {
        return jdbc.query("""
                SELECT al.id,al.codigo_alumno,al.nombres,al.apellidos,a.nivel,a.grado,a.seccion,
                    f.dni,f.fecha_nacimiento,f.direccion,f.nombre_apoderado,f.telefono_apoderado
                FROM alumno al JOIN aula a ON a.id=al.aula_id
                LEFT JOIN ficha_alumno f ON f.alumno_id=al.id
                WHERE al.id=? AND
                """ + ES_DOCENTE_DE_AULA + " ORDER BY f.id DESC LIMIT 1",
                (rs,i) -> new Ficha(new Alumno(rs.getInt(1),rs.getString(2),rs.getString(3),rs.getString(4)),
                rs.getString(5),rs.getInt(6),rs.getString(7),rs.getString(8),rs.getObject(9,LocalDate.class),
                rs.getString(10),rs.getString(11),rs.getString(12)), id,correo).stream().findFirst();
    }

    public List<AsistenciaAcademicaRepository.Total> resumen(String correo, int id) {
        return jdbc.query("""
                SELECT de.estado_asistencia,COUNT(*) FROM detalle_asistencia de
                JOIN alumno al ON al.id=de.alumno_id JOIN registro_asistencia r ON r.id=de.registro_id
                JOIN asignacion s ON s.id=r.asignacion_id JOIN docente d ON d.id=s.docente_id
                JOIN usuario u ON u.id=d.usuario_id
                WHERE de.alumno_id=? AND u.correo_electronico=? AND
                """ + ES_DOCENTE_DE_AULA + " GROUP BY de.estado_asistencia",
                (rs,i) -> new AsistenciaAcademicaRepository.Total(rs.getString(1),rs.getLong(2)),id,correo,correo);
    }

    public record Alumno(int id, String codigo, String nombres, String apellidos) {}
    public record Ficha(Alumno alumno, String nivel, int grado, String seccion, String dni, LocalDate nacimiento,
                        String direccion, String apoderado, String telefono) {}
}
