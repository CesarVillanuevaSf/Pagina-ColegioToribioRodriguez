package com.utp.Proyecto_ColegioToribio.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.utp.Proyecto_ColegioToribio.repository.IndicadoresEscolaresRepository;
import com.utp.Proyecto_ColegioToribio.repository.IndicadoresEscolaresRepository.Indicadores;

@Service
public class PortalEscolarService {

    private final JdbcTemplate jdbc;

    private final IndicadoresEscolaresRepository indicadores;

    public PortalEscolarService(JdbcTemplate jdbc, IndicadoresEscolaresRepository indicadores) {
        this.jdbc = jdbc;
        this.indicadores = indicadores;
    }

    public Indicadores indicadores() {
        return indicadores.consultar();
    }

    public List<Libro> libros() {
        return jdbc.query("""
                SELECT l.titulo, l.autor, l.editorial, c.nombre_categoria
                FROM libro_digital l
                LEFT JOIN categoria c ON c.id = l.categoria_id
                WHERE l.estado = 'activo'
                ORDER BY l.titulo, l.id
                """, (fila, numero) -> new Libro(fila.getString("titulo"), fila.getString("autor"),
                fila.getString("editorial"), fila.getString("nombre_categoria")));
    }

    public List<Asistencia> asistencia(String correo, boolean administrador) {
        return jdbc.query("""
                SELECT r.fecha, c.nombre_curso, a.grado, a.seccion, r.estado_asistencia
                FROM registro_asistencia r
                JOIN asignacion s ON s.id = r.asignacion_id
                JOIN curso c ON c.id = s.curso_id
                JOIN aula a ON a.id = s.aula_id
                LEFT JOIN docente d ON d.id = s.docente_id
                LEFT JOIN usuario u ON u.id = d.usuario_id
                WHERE ? = TRUE OR u.correo_electronico = ?
                ORDER BY r.fecha DESC, r.hora_registro DESC, r.id DESC
                LIMIT 100
                """, (fila, numero) -> new Asistencia(fila.getObject("fecha", LocalDate.class),
                fila.getString("nombre_curso"), fila.getInt("grado"), fila.getString("seccion"),
                fila.getString("estado_asistencia")), administrador, correo);
    }

    public record Libro(String titulo, String autor, String editorial, String categoria) {
    }

    public record Asistencia(LocalDate fecha, String curso, int grado, String seccion, String estado) {
    }
}
