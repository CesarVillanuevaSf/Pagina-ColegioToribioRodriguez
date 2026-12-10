package com.utp.Proyecto_ColegioToribio.repository;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.utp.Proyecto_ColegioToribio.dto.DocenteForm;

@Repository
public class DocenteRepository {

    private final JdbcTemplate jdbc;

    public DocenteRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Docente> docentes() {
        return jdbc.query("""
                SELECT id, nombres, apellidos, especialidad, correo_electronico
                FROM docente ORDER BY apellidos, nombres, id
                """, (fila, indice) -> new Docente(fila.getInt(1), fila.getString(2), fila.getString(3),
                fila.getString(4), fila.getString(5)));
    }

    public Optional<DocenteForm> buscar(int id) {
        return jdbc.query("""
                SELECT nombres, apellidos, dni, especialidad, correo_electronico FROM docente WHERE id = ?
                """, (fila, indice) -> new DocenteForm(fila.getString(1), fila.getString(2),
                fila.getString(3), fila.getString(4), fila.getString(5)), id).stream().findFirst();
    }

    public void crear(DocenteForm docente) {
        jdbc.update("""
                INSERT INTO docente (nombres, apellidos, dni, especialidad, correo_electronico)
                VALUES (?, ?, ?, ?, ?)
                """, docente.nombres().strip(), docente.apellidos().strip(), docente.dni(),
                docente.especialidad().strip(), docente.correo().strip().toLowerCase(Locale.ROOT));
    }

    public void actualizar(int id, DocenteForm docente) {
        jdbc.update("""
                UPDATE docente SET nombres = ?, apellidos = ?, dni = ?, especialidad = ?, correo_electronico = ?
                WHERE id = ?
                """, docente.nombres().strip(), docente.apellidos().strip(), docente.dni(),
                docente.especialidad().strip(), docente.correo().strip().toLowerCase(Locale.ROOT), id);
    }

    public record Docente(int id, String nombres, String apellidos, String especialidad, String correo) {
    }
}
