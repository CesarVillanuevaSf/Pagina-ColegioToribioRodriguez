package com.utp.Proyecto_ColegioToribio.controller;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import org.springframework.ui.Model;

import com.utp.Proyecto_ColegioToribio.service.PerfilAcademicoService;


@Controller 
public class PerfilController {
    
    private final Environment entorno;
    private final PerfilAcademicoService perfiles;

    public PerfilController(Environment entorno, PerfilAcademicoService perfiles) {
        this.entorno = entorno;
        this.perfiles = perfiles;
    }

    @GetMapping("/login")
    public String mostrarLogin(Model modelo) {
        modelo.addAttribute("demo", entorno.matchesProfiles("demo & !prod"));
        return "pages/login";
    }
    @GetMapping("/panel")
    public String mostrarPanel(Principal principal, HttpServletRequest solicitud, Model model) {
        model.addAttribute("correoUsuario", principal.getName());
        if (solicitud.isUserInRole("ALUMNO")) {
            model.addAttribute("perfilAlumno", perfiles.alumno(principal.getName()));
        }
        if (solicitud.isUserInRole("DOCENTE")) {
            model.addAttribute("perfilDocente", perfiles.docente(principal.getName()));
        }
        boolean administrador = solicitud.isUserInRole("ADMIN");
        model.addAttribute("esAdministrador", administrador);
        model.addAttribute("esBibliotecario", solicitud.isUserInRole("BIBLIOTECA"));
        model.addAttribute("esDirector", solicitud.isUserInRole("DIRECTOR"));
        model.addAttribute("puedeConsultarAsistencia", administrador
                || solicitud.isUserInRole("DOCENTE") || solicitud.isUserInRole("DIRECTOR")
                || solicitud.isUserInRole("ALUMNO"));
        return "pages/panel";
    }
    
}
