package com.utp.Proyecto_ColegioToribio.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.utp.Proyecto_ColegioToribio.dto.LibroForm;
import com.utp.Proyecto_ColegioToribio.service.GestionEscolarService;

import jakarta.validation.Valid;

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

    @GetMapping("/biblioteca")
    public String biblioteca(Model modelo) {
        modelo.addAttribute("libro", new LibroForm("", "", "", null, ""));
        modelo.addAttribute("libros", gestion.libros());
        return "admin/biblioteca";
    }

    @PostMapping("/biblioteca")
    public String crear(@Valid @ModelAttribute("libro") LibroForm libro, BindingResult errores, Model modelo) {
        if (errores.hasErrors()) {
            modelo.addAttribute("libros", gestion.libros());
            return "admin/biblioteca";
        }
        gestion.crearLibro(libro);
        return "redirect:/admin/biblioteca";
    }

    @PostMapping("/biblioteca/{id}/archivar")
    public String archivar(@PathVariable int id) {
        gestion.archivarLibro(id);
        return "redirect:/admin/biblioteca";
    }
}
