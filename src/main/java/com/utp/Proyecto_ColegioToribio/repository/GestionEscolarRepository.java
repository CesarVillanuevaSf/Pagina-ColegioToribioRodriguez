package com.utp.Proyecto_ColegioToribio.repository;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class GestionEscolarRepository {
    private final JdbcTemplate jdbc;

    public GestionEscolarRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Docente> docentes() {
        return jdbc.query("""
                SELECT nombres, apellidos, especialidad, correo_electronico
                FROM docente ORDER BY apellidos, nombres, id
                """, (fila, indice) -> new Docente(fila.getString(1), fila.getString(2),
                fila.getString(3), fila.getString(4)));
    }

    public record Docente(String nombres, String apellidos, String especialidad, String correo) {}
}
