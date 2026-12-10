package com.utp.Proyecto_ColegioToribio.config;

import java.time.Duration;
import java.util.Locale;
import java.util.Set;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.utp.Proyecto_ColegioToribio.repository.UsuarioRepository;

@Configuration
public class SecurityConfig {
    private static final Set<String> ROLES = Set.of("ADMIN", "DOCENTE", "ALUMNO", "BIBLIOTECA", "DIRECTOR", "USUARIO");

    @Bean
    @ConditionalOnWebApplication(type=ConditionalOnWebApplication.Type.SERVLET)
    public SecurityFilterChain securityFilterChain(HttpSecurity http, LoginSuccessHandler successHandler,
            AccesoEscolarProvider acceso, JdbcTemplate jdbc) throws Exception {
        http.authenticationManager(new ProviderManager(acceso))
            .addFilterAfter(new SesionEscolarFilter(jdbc),UsernamePasswordAuthenticationFilter.class)
            .headers(headers -> headers
                    .httpStrictTransportSecurity(hsts -> hsts.maxAgeInSeconds(Duration.ofDays(365).toSeconds()))
                    .contentSecurityPolicy(csp -> csp.policyDirectives(
                            "default-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'; form-action 'self'")))
            .authorizeHttpRequests(reglas -> reglas
                .requestMatchers("/", "/nosotros", "/contacto",
                        "/invitados", "/noticias", "/noticias/**", "/vacantes",
                        "/error", "/css/**", "/img/**", "/js/**", "/favicon.ico", "/actuator/health").permitAll()
                .requestMatchers("/actuator/**").denyAll()
                .requestMatchers("/reportes/asistencia").hasRole("DIRECTOR")
                .requestMatchers("/reportes/biblioteca").hasAnyRole("DIRECTOR","BIBLIOTECA")
                .requestMatchers("/alumnos", "/alumnos/**").hasRole("DOCENTE")
                .requestMatchers("/admin/biblioteca", "/admin/biblioteca/**").hasAnyRole("ADMIN","BIBLIOTECA")
                .requestMatchers("/admin/dashboard").hasAnyRole("ADMIN","DIRECTOR")
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/asistencia/registrar", "/asistencia/registrar/**").hasRole("DOCENTE")
                .requestMatchers("/asistencia").hasAnyRole("ADMIN","DOCENTE","DIRECTOR","ALUMNO")
                .requestMatchers("/biblioteca", "/biblioteca/**").hasAnyRole("DOCENTE","ALUMNO","BIBLIOTECA","ADMIN")
                .anyRequest().authenticated())
            .formLogin(login -> login.loginPage("/login").successHandler(successHandler)
                .failureHandler((request,response,error) -> {
                    String consulta = switch (error) {
                        case LockedException ignored -> "bloqueado";
                        case DisabledException ignored -> "inactiva";
                        default -> "error";
                    };
                    response.sendRedirect(request.getContextPath() + "/login?" + consulta);
                })
                .permitAll())
            .logout(logout -> logout.logoutSuccessUrl("/login?logout").permitAll());
        return http.build();
    }

    @Bean
    public UserDetailsService userDetailsService(UsuarioRepository usuarios) {
        return correo -> usuarios.findByCorreoElectronico(correo)
                .map(usuario -> new SesionEscolarFilter.CuentaEscolar(usuario.getId(),usuario.getSesionVersion(),
                        usuario.getCorreoElectronico(),usuario.getHashContrasena(),usuario.isActivo(),
                        AuthorityUtils.createAuthorityList("ROLE_" + rolSeguro(
                                usuario.getRol() == null ? null : usuario.getRol().getNombre()))))
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
    }

    private String rolSeguro(String rol) {
        if (rol == null || rol.isBlank()) {
            return "USUARIO";
        }
        String normalizado = rol.trim().toUpperCase(Locale.ROOT);
        if (normalizado.startsWith("ROLE_")) {
            normalizado = normalizado.substring(5);
        }
        return ROLES.contains(normalizado) ? normalizado : "USUARIO";
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
