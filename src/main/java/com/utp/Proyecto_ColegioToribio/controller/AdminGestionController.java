package com.utp.Proyecto_ColegioToribio.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.utp.Proyecto_ColegioToribio.service.GestionEscolarService;

@Controller
@RequestMapping("/admin")
public class AdminGestionController {
    private final GestionEscolarService gestion;

    public AdminGestionController(GestionEscolarService gestion) {
        this.gestion = gestion;
    }

    @GetMapping("/docentes")
    public String docentes(Model modelo) {
        modelo.addAttribute("docentes", gestion.docentes());
        return "admin/docentes";
    }
}
