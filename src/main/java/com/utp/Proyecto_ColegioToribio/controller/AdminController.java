package com.utp.Proyecto_ColegioToribio.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.utp.Proyecto_ColegioToribio.service.IndicadoresEscolaresService;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final IndicadoresEscolaresService portal;

    public AdminController(IndicadoresEscolaresService portal) {
        this.portal = portal;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model modelo) {
        modelo.addAttribute("indicadores", portal.indicadores());
        return "admin/dashboard";
    }
}
