package com.utp.Proyecto_ColegioToribio.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.utp.Proyecto_ColegioToribio.dto.ActividadForm;
import com.utp.Proyecto_ColegioToribio.model.ActividadEscolar;

@Repository
public class AgendaRepository {

    private final JdbcTemplate jdbc;

    public AgendaRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<ActividadEscolar> listar(boolean administrador, LocalDateTime ahora) {
        return jdbc.query("""
                SELECT id, titulo, inicio, fin, estado
                FROM actividad_escolar
                WHERE ? = TRUE OR (estado = 'PROGRAMADA' AND fin > ?)
                ORDER BY inicio, id
                """, (fila, indice) -> new ActividadEscolar(fila.getInt("id"), fila.getString("titulo"),
                fila.getObject("inicio", LocalDateTime.class), fila.getObject("fin", LocalDateTime.class),
                fila.getString("estado")), administrador, ahora);
    }

    public void crear(ActividadForm actividad) {
        jdbc.update("INSERT INTO actividad_escolar (titulo, inicio, fin) VALUES (?, ?, ?)",
                actividad.titulo().trim(), actividad.inicio(), actividad.fin());
    }

    public void cancelar(int id, LocalDateTime ahora) {
        jdbc.update("""
                UPDATE actividad_escolar SET estado = 'CANCELADA'
                WHERE id = ? AND estado = 'PROGRAMADA' AND fin > ?
                """, id, ahora);
    }

    public int finalizarVencidas(LocalDateTime ahora) {
        return jdbc.update("""
                UPDATE actividad_escolar SET estado = 'FINALIZADA'
                WHERE estado = 'PROGRAMADA' AND fin <= ?
                """, ahora);
    }
}
