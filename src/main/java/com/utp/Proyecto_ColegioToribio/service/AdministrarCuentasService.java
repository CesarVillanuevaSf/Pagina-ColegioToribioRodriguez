package com.utp.Proyecto_ColegioToribio.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.utp.Proyecto_ColegioToribio.repository.AsistenciaAcademicaRepository;

@Service
public class AdministrarCuentasService {
    private static final List<String> ROLES = List.of("ADMIN","DOCENTE","ALUMNO","BIBLIOTECA","DIRECTOR","USUARIO");
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final AsistenciaAcademicaRepository auditoria;

    public AdministrarCuentasService(JdbcTemplate jdbc, PasswordEncoder encoder, AsistenciaAcademicaRepository auditoria) {
        this.jdbc = jdbc;
        this.encoder = encoder;
        this.auditoria = auditoria;
    }

    public List<String> roles() {
        return ROLES;
    }

    @Transactional
    public void aprovisionar(String correo, String nombre, String rol, String clave, String actor) {
        validarClave(clave);
        correo = correo.strip().toLowerCase(Locale.ROOT);
        nombre = nombre.strip();
        if (!correo.matches("[^\\s@]+@[^\\s@]+[.][^\\s@]+") || correo.length() > 100
                || nombre.isEmpty() || nombre.length() > 100) {
            throw new IllegalArgumentException("Revisa el nombre y el correo institucional.");
        }
        int rolId = rol(rol);
        var claveGenerada = new org.springframework.jdbc.support.GeneratedKeyHolder();
        String email = correo;
        String visible = nombre;
        jdbc.update(con -> {
            var ps = con.prepareStatement("""
                    INSERT INTO usuario(nombre_usuario,correo_electronico,contraseña,estado,rol_id)
                    VALUES (?,?,?,1,?)
                    """, new String[] { "id" });
            ps.setString(1,visible);
            ps.setString(2,email);
            ps.setString(3,encoder.encode(clave));
            ps.setInt(4,rolId);
            return ps;
        },claveGenerada);
        auditoria.auditar(actor,"CUENTA_CREADA",java.util.Objects.requireNonNull(claveGenerada.getKey()).intValue());
    }

    @Transactional
    public void actualizar(int id, String rol, boolean activa, String clave, String actor) {
        jdbc.queryForList("SELECT id FROM Roles WHERE nombre='ADMIN' FOR UPDATE",Integer.class);
        if (jdbc.queryForList("""
                SELECT u.id FROM usuario u JOIN Roles r ON r.id=u.rol_id
                WHERE u.correo_electronico=? AND u.estado=1 AND UPPER(TRIM(r.nombre)) IN ('ADMIN','ROLE_ADMIN')
                FOR UPDATE
                """,Integer.class,actor).isEmpty()) {
            throw new IllegalArgumentException("La cuenta administradora ya no tiene acceso.");
        }
        var cuentas = jdbc.query("""
                SELECT correo_electronico FROM usuario WHERE id=? FOR UPDATE
                """,(rs,i) -> rs.getString(1),id);
        if (cuentas.isEmpty()) {
            throw new IllegalArgumentException("Cuenta no disponible.");
        }
        if (cuentas.getFirst().equalsIgnoreCase(actor) && (!activa || !"ADMIN".equals(rol))) {
            throw new IllegalArgumentException("Tu propia cuenta debe conservar el rol de administrador y estar activa.");
        }
        int rolId = rol(rol);
        if (clave != null && !clave.isEmpty()) {
            validarClave(clave);
            jdbc.update("UPDATE usuario SET contraseña=? WHERE id=?",encoder.encode(clave),id);
            jdbc.update("DELETE FROM acceso_intentos WHERE usuario_id=?",id);
        }
        jdbc.update("UPDATE usuario SET rol_id=?,estado=?,sesion_version=sesion_version+1 WHERE id=?",
                rolId,activa ? 1 : 0,id);
        auditoria.auditar(actor,"CUENTA_ACTUALIZADA",id);
    }

    @Transactional
    public void cambiarClave(String actor, String actual, String nueva) {
        validarClave(nueva);
        var cuentas = jdbc.query("""
                SELECT id,contraseña FROM usuario WHERE correo_electronico=? AND estado=1 FOR UPDATE
                """,(rs,i) -> new Credencial(rs.getInt(1),rs.getString(2)),actor);
        if (cuentas.isEmpty() || actual == null || actual.getBytes(StandardCharsets.UTF_8).length > 72
                || !encoder.matches(actual,cuentas.getFirst().hash())) {
            throw new IllegalArgumentException("La contraseña actual no es válida.");
        }
        int id = cuentas.getFirst().id();
        jdbc.update("UPDATE usuario SET contraseña=?,sesion_version=sesion_version+1 WHERE id=?",encoder.encode(nueva),id);
        jdbc.update("DELETE FROM acceso_intentos WHERE usuario_id=?",id);
        auditoria.auditar(actor,"CONTRASENA_CAMBIADA",id);
    }

    private record Credencial(int id, String hash) {}

    @Transactional
    public void vincular(int id, String identificador, String actor) {
        if (identificador == null || identificador.isBlank() || identificador.length() > 100) {
            throw new IllegalArgumentException("Ingresa un código de alumno o un correo de docente.");
        }
        var roles = jdbc.query("""
                SELECT r.nombre FROM usuario u JOIN Roles r ON r.id=u.rol_id WHERE u.id=? FOR UPDATE
                """, (rs,i) -> rs.getString(1),id);
        String rol = roles.stream().findFirst().map(r -> r.strip().toUpperCase(Locale.ROOT).replaceFirst("^ROLE_",""))
                .orElse("");
        String tabla;
        String columna;
        switch (rol) {
            case "ALUMNO" -> { tabla = "alumno"; columna = "codigo_alumno"; }
            case "DOCENTE" -> { tabla = "docente"; columna = "correo_electronico"; }
            default -> throw new IllegalArgumentException("El vínculo académico corresponde a un alumno o docente.");
        }
        if (Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM " + tabla + " WHERE usuario_id=?)",Boolean.class,id))) {
            throw new IllegalArgumentException("Esta cuenta ya tiene un perfil académico vinculado.");
        }
        int actualizados = jdbc.update("UPDATE " + tabla + " SET usuario_id=? WHERE " + columna + "=? AND usuario_id IS NULL",
                id,identificador.strip());
        if (actualizados != 1) {
            throw new IllegalArgumentException("El perfil no existe o ya pertenece a otra cuenta.");
        }
        auditoria.auditar(actor,"PERFIL_ACADEMICO_VINCULADO",id);
    }

    private int rol(String rol) {
        if (!ROLES.contains(rol)) {
            throw new IllegalArgumentException("Selecciona un rol permitido.");
        }
        var ids = jdbc.queryForList("""
                SELECT id FROM Roles WHERE UPPER(TRIM(nombre)) IN (?, ?)
                ORDER BY CASE WHEN UPPER(TRIM(nombre)) = ? THEN 0 ELSE 1 END, id
                """, Integer.class, rol, "ROLE_" + rol, rol);
        if (ids.isEmpty()) {
            throw new IllegalArgumentException("El rol no está instalado. Comprueba las migraciones.");
        }
        return ids.getFirst();
    }

    private void validarClave(String clave) {
        if (clave == null || clave.length() < 12 || clave.getBytes(StandardCharsets.UTF_8).length > 72
                || clave.isBlank()) {
            throw new IllegalArgumentException("Usa una contraseña de al menos 12 caracteres y hasta 72 bytes.");
        }
    }
}
