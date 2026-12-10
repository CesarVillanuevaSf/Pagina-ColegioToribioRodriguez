package com.utp.Proyecto_ColegioToribio.config;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class AccesoEscolarProvider implements AuthenticationProvider {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaccion;
    private final DaoAuthenticationProvider dao;
    private final Duration bloqueo;

    public AccesoEscolarProvider(JdbcTemplate jdbc, PlatformTransactionManager gestor, UserDetailsService usuarios,
            PasswordEncoder encoder, @Value("${colegio.acceso.duracion-bloqueo:PT5M}") Duration bloqueo) {
        this.jdbc = jdbc;
        this.transaccion = new TransactionTemplate(gestor);
        this.dao = new DaoAuthenticationProvider(usuarios);
        this.dao.setPasswordEncoder(encoder);
        this.dao.setPreAuthenticationChecks(user -> {});
        this.dao.setPostAuthenticationChecks(user -> {});
        this.bloqueo = bloqueo;
    }

    @Override
    public Authentication authenticate(Authentication ingreso) {
        String entrada = ingreso.getName().strip();
        String claveIngresada = java.util.Objects.toString(ingreso.getCredentials(),"");
        if (entrada.isBlank() || entrada.length() > 100 || claveIngresada.length() > 72
                || claveIngresada.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new BadCredentialsException("Credenciales inválidas");
        }
        String clave = entrada.toLowerCase(Locale.ROOT);
        var estado = transaccion.execute(status -> intentar(clave, ingreso));
        if (estado == null) {
            throw new BadCredentialsException("Credenciales inválidas");
        }
        if (estado.error() != null) {
            throw estado.error();
        }
        return estado.acceso();
    }

    private Resultado intentar(String clave, Authentication ingreso) {
        var cuentas = clave.contains("@") ? jdbc.query("""
                SELECT id,correo_electronico,estado FROM usuario WHERE correo_electronico=? FOR UPDATE
                """, (rs,i) -> new Cuenta(rs.getInt(1),rs.getString(2),rs.getInt(3) == 1),clave) : jdbc.query("""
                SELECT u.id,u.correo_electronico,u.estado FROM alumno a JOIN usuario u ON u.id=a.usuario_id
                JOIN Roles r ON r.id=u.rol_id
                WHERE UPPER(a.codigo_alumno)=UPPER(?) AND UPPER(TRIM(r.nombre)) IN ('ALUMNO','ROLE_ALUMNO') FOR UPDATE
                """, (rs,i) -> new Cuenta(rs.getInt(1),rs.getString(2),rs.getInt(3) == 1),clave);

        if (cuentas.isEmpty()) {
            return new Resultado(dao.authenticate(token("",ingreso)),null);
        }
        Cuenta cuenta = cuentas.getFirst();
        LocalDateTime ahora = LocalDateTime.now(ZoneOffset.UTC);
        var intentos = jdbc.query("SELECT fallos,vence FROM acceso_intentos WHERE usuario_id=?",
                (rs,i) -> new Intentos(rs.getInt(1),rs.getObject(2,LocalDateTime.class)),cuenta.id());
        Intentos previo = intentos.stream().filter(i -> i.vence().isAfter(ahora)).findFirst().orElse(null);
        if (previo != null && previo.fallos() >= 3) {
            return bloqueado();
        }
        try {
            Authentication valido = dao.authenticate(token(cuenta.correo(),ingreso));
            if (!cuenta.activa()) {
                return new Resultado(null,new DisabledException("La cuenta está inactiva"));
            }
            jdbc.update("DELETE FROM acceso_intentos WHERE usuario_id=?",cuenta.id());
            return new Resultado(valido,null);
        } catch (BadCredentialsException e) {
            int fallos = previo == null ? 1 : previo.fallos() + 1;
            LocalDateTime vence = ahora.plus(bloqueo);
            if (intentos.isEmpty()) {
                jdbc.update("INSERT INTO acceso_intentos(usuario_id,fallos,vence) VALUES (?,?,?)",cuenta.id(),fallos,vence);
            } else {
                jdbc.update("UPDATE acceso_intentos SET fallos=?,vence=? WHERE usuario_id=?",fallos,vence,cuenta.id());
            }
            return fallos >= 3 ? bloqueado() : new Resultado(null,e);
        } catch (AuthenticationException e) {
            return new Resultado(null,e);
        }
    }

    private Resultado bloqueado() {
        return new Resultado(null,new LockedException("Intentos de ingreso temporalmente limitados"));
    }

    private UsernamePasswordAuthenticationToken token(String cuenta, Authentication original) {
        var token = UsernamePasswordAuthenticationToken.unauthenticated(cuenta,original.getCredentials());
        token.setDetails(original.getDetails());
        return token;
    }

    @Override
    public boolean supports(Class<?> tipo) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(tipo);
    }

    private record Resultado(Authentication acceso, AuthenticationException error) {}
    private record Cuenta(int id, String correo, boolean activa) {}
    private record Intentos(int fallos, LocalDateTime vence) {}
}
