package com.utp.Proyecto_ColegioToribio.config;

import java.util.Locale;
import java.util.Set;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.utp.Proyecto_ColegioToribio.repository.UsuarioRepository;

@Configuration
public class SecurityConfig {
    // Solo se reconocen roles autorizados. Una cuenta sin rol tendrá acceso de USUARIO.
    private static final Set<String> ROLES = Set.of(
            "ADMIN", "DOCENTE", "ALUMNO", "BIBLIOTECA", "DIRECTOR", "USUARIO");

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
            LoginSuccessHandler successHandler) throws Exception {
        http.authorizeHttpRequests(reglas -> reglas
                .requestMatchers("/", "/nosotros", "/servicios", "/contacto",
                        "/error", "/css/**", "/img/**", "/js/**", "/favicon.ico").permitAll()
                // Se definen las rutas específicas ANTES de /admin/**.
                .requestMatchers("/admin/biblioteca", "/admin/biblioteca/**")
                    .hasAnyRole("ADMIN", "BIBLIOTECA")
                .requestMatchers("/admin/dashboard").hasAnyRole("ADMIN", "DIRECTOR")
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/asistencia/registrar", "/asistencia/registrar/**")
                    .hasAnyRole("ADMIN", "DOCENTE")
                .requestMatchers("/asistencia").hasAnyRole("ADMIN", "DOCENTE", "DIRECTOR")
                .anyRequest().authenticated()
        ).formLogin(login -> login
                .loginPage("/login")
                .successHandler(successHandler)
                .permitAll()
        ).logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .permitAll()
        );
        return http.build();
    }

    @Bean
    public UserDetailsService userDetailsService(UsuarioRepository usuarios) {
        return correo -> usuarios.findByCorreoElectronico(correo)
                .map(usuario -> User.withUsername(usuario.getCorreoElectronico())
                        .password(usuario.getHashContrasena())
                        .disabled(!usuario.isActivo())
                        .roles(rolSeguro(usuario.getRol() == null ? null : usuario.getRol().getNombre()))
                        .build())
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
