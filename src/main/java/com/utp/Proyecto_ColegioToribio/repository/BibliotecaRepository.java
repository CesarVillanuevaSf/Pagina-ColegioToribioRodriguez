package com.utp.Proyecto_ColegioToribio.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class BibliotecaRepository {
    private static final String LIBROS = """
            SELECT l.id,l.titulo,l.autor,l.editorial,l.año_publicacion,
                   l.categoria_id,c.nombre_categoria,l.estado,l.archivo_gestionado
            FROM libro_digital l LEFT JOIN categoria c ON c.id=l.categoria_id
            """;
    private static final RowMapper<Libro> LIBRO = (rs, i) -> new Libro(rs.getInt(1), rs.getString(2),
            rs.getString(3), rs.getString(4), rs.getInt(5), rs.getObject(6,Integer.class),
            rs.getString(7), rs.getString(8), rs.getString(9));
    private static final String CONSULTAS = """
            FROM consulta_libro q LEFT JOIN libro_digital l ON l.id=q.libro_id
            LEFT JOIN categoria c ON c.id=l.categoria_id
            WHERE (? IS NULL OR q.fecha_hora>=?) AND (? IS NULL OR q.fecha_hora<?)
              AND (? IS NULL OR l.categoria_id=?)
            """;

    private final JdbcTemplate jdbc;

    public BibliotecaRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Categoria> categorias() {
        return jdbc.query("SELECT id,nombre_categoria FROM categoria ORDER BY nombre_categoria",
                (rs,i) -> new Categoria(rs.getInt(1), rs.getString(2)));
    }

    public List<Libro> buscar(String titulo, String autor, Integer categoria, boolean admin, int inicio, int limite) {
        return jdbc.query(LIBROS + """
                WHERE (?=TRUE OR l.estado='activo')
                  AND (? IS NULL OR l.titulo LIKE ? ESCAPE '!')
                  AND (? IS NULL OR l.autor LIKE ? ESCAPE '!')
                  AND (? IS NULL OR l.categoria_id=?)
                ORDER BY l.titulo,l.id LIMIT ? OFFSET ?
                """, LIBRO, admin, titulo, patron(titulo), autor, patron(autor), categoria, categoria, limite, inicio);
    }

    public Optional<Libro> libro(int id) {
        return jdbc.query(LIBROS + " WHERE l.id=?", LIBRO, id).stream().findFirst();
    }

    public void bloquearEscritura() {
        jdbc.queryForObject("SELECT id FROM bloqueo_catalogo WHERE id=1 FOR UPDATE", Integer.class);
    }

    public boolean duplicado(String titulo, String autor, Integer excluir) {
        Long cantidad = jdbc.queryForObject("""
                SELECT COUNT(*) FROM libro_digital
                WHERE titulo=? AND autor=? AND (? IS NULL OR id<>?)
                """, Long.class, titulo, autor, excluir, excluir);
        return cantidad != null && cantidad > 0;
    }

    public int guardar(Integer id, String titulo, String autor, String editorial,
            int anio, int categoria, String archivo) {
        if (id == null) {
            var clave = new org.springframework.jdbc.support.GeneratedKeyHolder();
            jdbc.update(con -> {
                var ps = con.prepareStatement("""
                        INSERT INTO libro_digital(titulo,autor,editorial,año_publicacion,categoria_id,ruta_archivo,archivo_gestionado)
                        VALUES (?,?,?,?,?,?,?)
                        """, new String[]{"id"});
                ps.setString(1, titulo);
                ps.setString(2, autor);
                ps.setString(3, editorial);
                ps.setInt(4, anio);
                ps.setInt(5, categoria);
                ps.setString(6, archivo);
                ps.setString(7, archivo);
                return ps;
            }, clave);
            return java.util.Objects.requireNonNull(clave.getKey()).intValue();
        }
        jdbc.update("""
                UPDATE libro_digital SET titulo=?,autor=?,editorial=?,año_publicacion=?,categoria_id=?,
                    ruta_archivo=COALESCE(?,ruta_archivo),archivo_gestionado=COALESCE(?,archivo_gestionado)
                WHERE id=?
                """, titulo, autor, editorial, anio, categoria, archivo, archivo, id);
        return id;
    }

    public void archivar(int id) {
        jdbc.update("UPDATE libro_digital SET estado='archivado' WHERE id=? AND estado='activo'", id);
    }

    public boolean registrarLectura(int libro, String correo) {
        return jdbc.update("""
                INSERT INTO consulta_libro(usuario_id,libro_id,fecha_hora)
                SELECT u.id,l.id,? FROM usuario u CROSS JOIN libro_digital l
                WHERE u.correo_electronico=? AND u.estado=1 AND l.id=? AND l.estado='activo'
                """, LocalDateTime.now(ZoneId.of("America/Lima")), correo, libro) == 1;
    }

    public long total(LocalDate inicio, LocalDate fin, Integer categoria) {
        return jdbc.queryForObject("SELECT COUNT(*) " + CONSULTAS, Long.class, parametros(inicio, fin, categoria));
    }

    public List<Conteo> ranking(LocalDate inicio, LocalDate fin, Integer categoria) {
        return jdbc.query("""
                SELECT COALESCE(l.titulo,'Libro sin referencia'),COUNT(*) AS cantidad
                """ + CONSULTAS + """
                GROUP BY l.id,l.titulo ORDER BY cantidad DESC,l.id LIMIT 20
                """, (rs,i) -> new Conteo(rs.getString(1), rs.getLong(2)), parametros(inicio, fin, categoria));
    }

    public List<Conteo> porCategoria(LocalDate inicio, LocalDate fin, Integer categoria) {
        return jdbc.query("""
                SELECT COALESCE(c.nombre_categoria,'Sin categoría'),COUNT(*) AS cantidad
                """ + CONSULTAS + """
                GROUP BY c.id,c.nombre_categoria ORDER BY cantidad DESC,c.id
                """, (rs,i) -> new Conteo(rs.getString(1), rs.getLong(2)), parametros(inicio, fin, categoria));
    }

    private Object[] parametros(LocalDate inicio, LocalDate fin, Integer categoria) {
        return new Object[]{inicio, inicio, fin, fin == null ? null : fin.plusDays(1), categoria, categoria};
    }

    private String patron(String texto) {
        return texto == null ? null : "%" + texto.replace("!","!!").replace("%","!%").replace("_","!_") + "%";
    }

    public record Libro(int id, String titulo, String autor, String editorial, int anio, Integer categoriaId,
                        String categoria, String estado, String archivo) {}
    public record Categoria(int id, String nombre) {}
    public record Conteo(String nombre, long cantidad) {}
}
