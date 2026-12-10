package com.utp.Proyecto_ColegioToribio.repository;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CuentasEscolaresRepository {

    private final JdbcTemplate jdbc;

    public CuentasEscolaresRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<String> nombrePorCorreo(String correo) {
        return jdbc.query("SELECT nombre_usuario FROM usuario WHERE correo_electronico = ?",
                (fila, indice) -> fila.getString(1), correo).stream().findFirst();
    }

    public void cambiarNombre(String correo, String nombre) {
        jdbc.update("UPDATE usuario SET nombre_usuario = ? WHERE correo_electronico = ?", nombre, correo);
    }

    public List<Cuenta> listar() {
        return jdbc.query("""
                SELECT u.id, u.nombre_usuario, u.correo_electronico, u.estado, r.nombre
                FROM usuario u LEFT JOIN Roles r ON r.id = u.rol_id
                ORDER BY u.nombre_usuario, u.id
                """, (fila, indice) -> new Cuenta(fila.getInt(1), fila.getString(2), fila.getString(3),
                fila.getInt(4) == 1, normalizarRol(fila.getString(5))));
    }

    private String normalizarRol(String rol) {
        return rol == null ? "" : rol.strip().toUpperCase(Locale.ROOT).replaceFirst("^ROLE_", "");
    }

    public record Cuenta(int id, String nombre, String correo, boolean activa, String rol) {
    }
}
