package com.utp.Proyecto_ColegioToribio.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.utp.Proyecto_ColegioToribio.service.DocenteService;

@Controller
@RequestMapping("/admin")
public class AdminDocentesController {
    private final DocenteService docentes;

    public AdminDocentesController(DocenteService docentes) {
        this.docentes = docentes;
    }

    @GetMapping("/docentes")
    public String docentes(Model modelo) {
        modelo.addAttribute("docentes", docentes.docentes());
        return "admin/docentes";
    }
}
