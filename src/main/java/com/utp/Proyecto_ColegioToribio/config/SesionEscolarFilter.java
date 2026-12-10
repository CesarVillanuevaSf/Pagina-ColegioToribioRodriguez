package com.utp.Proyecto_ColegioToribio.config;

import java.io.IOException;
import java.util.Collection;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;

public class SesionEscolarFilter extends OncePerRequestFilter {
    private final JdbcTemplate jdbc;

    public SesionEscolarFilter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest solicitud, HttpServletResponse respuesta, FilterChain cadena)
            throws IOException, ServletException {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CuentaEscolar cuenta) {
            var versiones = jdbc.queryForList(
                    "SELECT sesion_version FROM usuario WHERE id=? AND estado=1",Integer.class,cuenta.id());
            if (versiones.isEmpty() || versiones.getFirst() != cuenta.version()) {
                new SecurityContextLogoutHandler().logout(solicitud,respuesta,auth);
                respuesta.sendRedirect(solicitud.getContextPath() + "/login?sesion");
                return;
            }
        }
        cadena.doFilter(solicitud,respuesta);
    }

    public static final class CuentaEscolar extends User {
        private static final long serialVersionUID = 1L;
        private final int id;
        private final int version;

        public CuentaEscolar(int id, int version, String correo, String hash, boolean activa,
                Collection<? extends GrantedAuthority> roles) {
            super(correo,hash,activa,true,true,true,roles);
            this.id = id;
            this.version = version;
        }
        public int id() { return id; }
        public int version() { return version; }
    }
}
