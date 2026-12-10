package com.utp.Proyecto_ColegioToribio.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import com.utp.Proyecto_ColegioToribio.dto.PublicacionForm;
import com.utp.Proyecto_ColegioToribio.dto.PublicacionForm.Tipo;

@Repository
public class PublicacionRepository {

    private static final String PUBLICACIONES = """
            SELECT p.id, p.titulo, p.contenido, p.tipo, p.publicada_en,
                (SELECT MIN(i.id) FROM imagen_publicacion i WHERE i.publicacion_id = p.id) AS portada
            FROM publicacion_escolar p
            """;
    private static final RowMapper<Publicacion> PUBLICACION = (fila, numero) -> new Publicacion(
            fila.getInt("id"), fila.getString("titulo"), fila.getString("contenido"),
            Tipo.valueOf(fila.getString("tipo")), fila.getObject("publicada_en", LocalDateTime.class),
            fila.getObject("portada", Integer.class));

    private final JdbcTemplate jdbc;

    public PublicacionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Publicacion> noticias(long offset, int limite) {
        return jdbc.query(PUBLICACIONES + """
                WHERE p.tipo = 'NOTICIA' ORDER BY p.publicada_en DESC, p.id DESC LIMIT ? OFFSET ?
                """, PUBLICACION, limite, offset);
    }

    public List<Publicacion> anuncios() {
        return jdbc.query(PUBLICACIONES + """
                WHERE p.tipo = 'AVISO' ORDER BY p.publicada_en DESC, p.id DESC LIMIT 8
                """, PUBLICACION);
    }

    public List<Publicacion> vacantes() {
        return jdbc.query(PUBLICACIONES + """
                WHERE p.tipo = 'VACANTES' ORDER BY p.publicada_en DESC, p.id DESC LIMIT 10
                """, PUBLICACION);
    }

    public List<Publicacion> recientes() {
        return jdbc.query(PUBLICACIONES + " ORDER BY p.publicada_en DESC, p.id DESC LIMIT 30", PUBLICACION);
    }

    public Optional<Publicacion> buscar(int id) {
        return jdbc.query(PUBLICACIONES + " WHERE p.id = ?", PUBLICACION, id).stream().findFirst();
    }

    public List<Integer> imagenes(int publicacion) {
        return jdbc.queryForList("SELECT id FROM imagen_publicacion WHERE publicacion_id = ? ORDER BY id",
                Integer.class, publicacion);
    }

    public Optional<byte[]> imagen(int id) {
        return jdbc.query("SELECT datos FROM imagen_publicacion WHERE id = ?",
                (fila, numero) -> fila.getBytes(1), id).stream().findFirst();
    }

    public int guardar(PublicacionForm formulario, List<byte[]> imagenes) {
        var clave = new GeneratedKeyHolder();
        jdbc.update(conexion -> {
            var sentencia = conexion.prepareStatement("""
                    INSERT INTO publicacion_escolar (titulo, contenido, tipo) VALUES (?, ?, ?)
                    """, new String[] { "id" });
            sentencia.setString(1, formulario.titulo().strip());
            sentencia.setString(2, formulario.contenido().strip());
            sentencia.setString(3, formulario.tipo().name());
            return sentencia;
        }, clave);
        int id = Objects.requireNonNull(clave.getKey()).intValue();
        guardarImagenes(id, imagenes);
        return id;
    }

    public boolean actualizar(int id, PublicacionForm formulario, List<byte[]> imagenes) {
        if (jdbc.queryForList("SELECT id FROM publicacion_escolar WHERE id = ? FOR UPDATE",
                Integer.class, id).isEmpty()) {
            return false;
        }
        jdbc.update("UPDATE publicacion_escolar SET titulo = ?, contenido = ?, tipo = ? WHERE id = ?",
                formulario.titulo().strip(), formulario.contenido().strip(), formulario.tipo().name(), id);
        if (!imagenes.isEmpty()) {
            jdbc.update("DELETE FROM imagen_publicacion WHERE publicacion_id = ?", id);
            guardarImagenes(id, imagenes);
        }
        return true;
    }

    public boolean eliminar(int id) {
        return jdbc.update("DELETE FROM publicacion_escolar WHERE id = ?", id) == 1;
    }

    private void guardarImagenes(int id, List<byte[]> imagenes) {
        for (byte[] imagen : imagenes) {
            jdbc.update("INSERT INTO imagen_publicacion (publicacion_id, datos) VALUES (?, ?)", id, imagen);
        }
    }

    public record Publicacion(int id, String titulo, String contenido, Tipo tipo,
            LocalDateTime fecha, Integer portada) {
        public String resumen() {
            return contenido.length() <= 160 ? contenido : contenido.substring(0, 157).stripTrailing() + "...";
        }
    }
}
