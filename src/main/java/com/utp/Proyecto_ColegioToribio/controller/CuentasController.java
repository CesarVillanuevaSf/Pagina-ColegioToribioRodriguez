package com.utp.Proyecto_ColegioToribio.controller;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import com.utp.Proyecto_ColegioToribio.dto.PerfilForm;
import com.utp.Proyecto_ColegioToribio.service.CuentasEscolaresService;

import jakarta.validation.Valid;

@Controller
public class CuentasController {

    private final CuentasEscolaresService cuentas;

    public CuentasController(CuentasEscolaresService cuentas) {
        this.cuentas = cuentas;
    }

    @GetMapping("/perfil")
    public String perfil(Principal principal, Model modelo) {
        modelo.addAttribute("correo", principal.getName());
        modelo.addAttribute("perfil", cuentas.perfil(principal.getName()));
        return "pages/perfil";
    }

    @PostMapping("/perfil")
    public String actualizar(@Valid @ModelAttribute("perfil") PerfilForm perfil, BindingResult errores,
            Principal principal, Model modelo) {
        if (errores.hasErrors()) {
            modelo.addAttribute("correo", principal.getName());
            return "pages/perfil";
        }
        cuentas.actualizarPerfil(principal.getName(), perfil);
        return "redirect:/perfil?guardado";
    }

    @GetMapping("/admin/usuarios")
    public String usuarios(Model modelo) {
        modelo.addAttribute("cuentas", cuentas.listar());
        return "admin/usuarios";
    }
}
