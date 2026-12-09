package com.utp.Proyecto_ColegioToribio.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.utp.Proyecto_ColegioToribio.service.PortalEscolarService;

@Controller
public class PortalController {

    private final PortalEscolarService portal;

    public PortalController(PortalEscolarService portal) {
        this.portal = portal;
    }

    @GetMapping("/biblioteca")
    public String biblioteca(Model model) {
        model.addAttribute("libros", portal.libros());
        return "pages/biblioteca";
    }

    @GetMapping("/asistencia")
    public String asistencia(Authentication cuenta, Model model) {
        boolean administrador = cuenta.getAuthorities().stream()
                .anyMatch(autoridad -> autoridad.getAuthority().equals("ROLE_ADMIN")
                        || autoridad.getAuthority().equals("ROLE_DIRECTOR"));
        model.addAttribute("registros", portal.asistencia(cuenta.getName(), administrador));
        return "pages/asistencia";
    }
}
