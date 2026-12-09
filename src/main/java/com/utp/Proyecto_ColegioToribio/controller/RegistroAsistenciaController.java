package com.utp.Proyecto_ColegioToribio.controller;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.utp.Proyecto_ColegioToribio.service.RegistroAsistenciaService;
import com.utp.Proyecto_ColegioToribio.service.RegistroAsistenciaService.Estado;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class RegistroAsistenciaController {

    private final RegistroAsistenciaService asistencia;

    public RegistroAsistenciaController(RegistroAsistenciaService asistencia) {
        this.asistencia = asistencia;
    }

    @GetMapping("/asistencia/registrar")
    public String formulario(Principal cuenta, HttpServletRequest solicitud, Model modelo) {
        modelo.addAttribute("asignaciones", asistencia.asignaciones(cuenta.getName(), solicitud.isUserInRole("ADMIN")));
        return "pages/registrar-asistencia";
    }

    @PostMapping("/asistencia/registrar")
    public String registrar(@RequestParam int asignacion, @RequestParam Estado estado,
            Principal cuenta, HttpServletRequest solicitud) {
        asistencia.registrar(asignacion, estado, cuenta.getName(), solicitud.isUserInRole("ADMIN"));
        return "redirect:/asistencia?guardado";
    }
}
