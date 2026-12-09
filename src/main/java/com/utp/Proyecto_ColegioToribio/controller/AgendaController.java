package com.utp.Proyecto_ColegioToribio.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import com.utp.Proyecto_ColegioToribio.dto.ActividadForm;
import com.utp.Proyecto_ColegioToribio.service.AgendaService;

import jakarta.validation.Valid;

@Controller
public class AgendaController {

    private final AgendaService agenda;

    public AgendaController(AgendaService agenda) {
        this.agenda = agenda;
    }

    @GetMapping("/agenda")
    public String verAgenda(Model modelo) {
        modelo.addAttribute("actividades", agenda.listar(false));
        return "pages/agenda";
    }

    @GetMapping("/admin/agenda")
    public String administrar(Model modelo) {
        modelo.addAttribute("formulario", new ActividadForm("", null, null));
        modelo.addAttribute("actividades", agenda.listar(true));
        return "admin/agenda";
    }

    @PostMapping("/admin/agenda")
    public String crear(@Valid @ModelAttribute("formulario") ActividadForm formulario,
            BindingResult errores, Model modelo) {
        if (!errores.hasErrors() && !agenda.horarioValido(formulario)) {
            errores.reject("horario", "El inicio debe estar en el futuro y el fin debe ser posterior.");
        }
        if (errores.hasErrors()) {
            modelo.addAttribute("actividades", agenda.listar(true));
            return "admin/agenda";
        }
        agenda.crear(formulario);
        return "redirect:/admin/agenda";
    }

    @PostMapping("/admin/agenda/{id}/cancelar")
    public String cancelar(@PathVariable int id) {
        agenda.cancelar(id);
        return "redirect:/admin/agenda";
    }
}
