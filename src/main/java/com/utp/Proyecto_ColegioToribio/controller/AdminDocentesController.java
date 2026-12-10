package com.utp.Proyecto_ColegioToribio.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.utp.Proyecto_ColegioToribio.dto.DocenteForm;
import com.utp.Proyecto_ColegioToribio.service.DocenteService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/admin/docentes")
public class AdminDocentesController {

    private final DocenteService docentes;

    public AdminDocentesController(DocenteService docentes) {
        this.docentes = docentes;
    }

    @GetMapping
    public String docentes(Model modelo) {
        modelo.addAttribute("docentes", docentes.docentes());
        return "admin/docentes";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model modelo) {
        modelo.addAttribute("ficha", new DocenteForm("", "", "", "", ""));
        return formulario(null, modelo);
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable int id, Model modelo) {
        modelo.addAttribute("ficha", docentes.ficha(id));
        return formulario(id, modelo);
    }

    @PostMapping({"/nuevo", "/{id}/editar"})
    public String guardar(@PathVariable(required = false) Integer id,
            @Valid @ModelAttribute("ficha") DocenteForm ficha, BindingResult errores, Model modelo,
            RedirectAttributes aviso) {
        if (errores.hasErrors()) {
            return formulario(id, modelo);
        }
        try {
            docentes.guardar(id, ficha);
        } catch (IllegalArgumentException error) {
            errores.reject("docente", error.getMessage());
            return formulario(id, modelo);
        }
        aviso.addFlashAttribute("aviso", id == null ? "Ficha docente creada." : "Ficha docente actualizada.");
        return "redirect:/admin/docentes";
    }

    private String formulario(Integer id, Model modelo) {
        modelo.addAttribute("idDocente", id);
        return "admin/editar-docente";
    }
}
