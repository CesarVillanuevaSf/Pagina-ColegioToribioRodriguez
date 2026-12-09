package com.utp.Proyecto_ColegioToribio.config;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class LoginSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    @Override
    protected String determineTargetUrl(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) {
        if (tieneRol(authentication, "ROLE_ADMIN") || tieneRol(authentication, "ROLE_DIRECTOR")) {
            return "/admin/dashboard";
        }
        if (tieneRol(authentication, "ROLE_BIBLIOTECA")) {
            return "/admin/biblioteca";
        }
        return "/panel";
    }

    private boolean tieneRol(Authentication autenticacion, String rol) {
        return autenticacion.getAuthorities().stream()
                .anyMatch(autoridad -> rol.equals(autoridad.getAuthority()));
    }
}
