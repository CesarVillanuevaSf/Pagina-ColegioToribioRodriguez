package com.utp.Proyecto_ColegioToribio.repository;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.utp.Proyecto_ColegioToribio.dto.LibroForm;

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
                """, (fila, indice) -> new Docente(fila.getString(1), fila.getString(2), fila.getString(3),
                fila.getString(4)));
    }

    public List<Libro> libros() {
        return jdbc.query("""
                SELECT id, titulo, autor, editorial, estado
                FROM libro_digital ORDER BY titulo, id
                """, (fila, indice) -> new Libro(fila.getInt(1), fila.getString(2), fila.getString(3),
                fila.getString(4), fila.getString(5)));
    }

    public void crearLibro(LibroForm libro) {
        jdbc.update("""
                INSERT INTO libro_digital (titulo, autor, editorial, año_publicacion, ruta_archivo)
                VALUES (?, ?, ?, ?, ?)
                """, libro.titulo().trim(), libro.autor().trim(), libro.editorial().trim(),
                libro.publicacion(), libro.referencia().trim());
    }

    public void archivarLibro(int id) {
        jdbc.update("UPDATE libro_digital SET estado = 'archivado' WHERE id = ? AND estado = 'activo'", id);
    }

    public record Docente(String nombres, String apellidos, String especialidad, String correo) {
    }

    public record Libro(int id, String titulo, String autor, String editorial, String estado) {
    }
}
