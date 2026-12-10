package com.utp.Proyecto_ColegioToribio.controller;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.utp.Proyecto_ColegioToribio.dto.PerfilForm;
import com.utp.Proyecto_ColegioToribio.service.CuentasEscolaresService;
import com.utp.Proyecto_ColegioToribio.service.AdministrarCuentasService;

import jakarta.validation.Valid;

@Controller
public class CuentasController {

    private final CuentasEscolaresService cuentas;
    private final AdministrarCuentasService administracion;

    public CuentasController(CuentasEscolaresService cuentas, AdministrarCuentasService administracion) {
        this.cuentas = cuentas;
        this.administracion = administracion;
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
        modelo.addAttribute("roles", administracion.roles());
        return "admin/usuarios";
    }

    @PostMapping("/perfil/clave")
    public String cambiarClave(@RequestParam String actual, @RequestParam String nueva,
            @RequestParam String confirmar, org.springframework.security.core.Authentication cuenta,
            jakarta.servlet.http.HttpServletRequest request, jakarta.servlet.http.HttpServletResponse response,
            RedirectAttributes flash) {
        try {
            if (!nueva.equals(confirmar)) {
                throw new IllegalArgumentException("Las contraseñas nuevas no coinciden.");
            }
            administracion.cambiarClave(cuenta.getName(),actual,nueva);
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("errorClave",e.getMessage());
            return "redirect:/perfil";
        }
        new org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler()
                .logout(request,response,cuenta);
        return "redirect:/login?clave";
    }
}
