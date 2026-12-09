package com.utp.Proyecto_ColegioToribio.config;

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
    
    @Bean 
    public SecurityFilterChain securityFilterChain(HttpSecurity http, LoginSuccessHandler successHandler) throws Exception {
        http 
        .authorizeHttpRequests(reglas -> reglas
            .requestMatchers("/", "/error").permitAll() 
            .anyRequest().authenticated() 
        )
        .formLogin(login -> login
            .loginPage("/login") 
            .successHandler(successHandler)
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
                    .roles("USUARIO")
                    .build())
            .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
}

@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
}
}
