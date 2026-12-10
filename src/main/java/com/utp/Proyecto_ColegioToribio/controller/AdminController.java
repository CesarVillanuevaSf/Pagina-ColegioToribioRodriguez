package com.utp.Proyecto_ColegioToribio.controller;

import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.utp.Proyecto_ColegioToribio.repository.IndicadoresEscolaresRepository.AsistenciaSeccion;
import com.utp.Proyecto_ColegioToribio.service.IndicadoresEscolaresService;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final IndicadoresEscolaresService portal;

    public AdminController(IndicadoresEscolaresService portal) {
        this.portal = portal;
    }

    @GetMapping("/dashboard")
    public String dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            Model modelo) {
        LocalDate dia = fecha == null ? LocalDate.now(ZoneId.of("America/Lima")) : fecha;
        var secciones = portal.asistenciaPorSeccion(dia);
        long escala = secciones.stream().mapToLong(AsistenciaSeccion::matriculados).max().orElse(0);
        modelo.addAttribute("fecha", dia);
        modelo.addAttribute("secciones", secciones);
        modelo.addAttribute("escala", Math.max(1, escala));
        modelo.addAttribute("indicadores", portal.indicadores());
        return "admin/dashboard";
    }
}
