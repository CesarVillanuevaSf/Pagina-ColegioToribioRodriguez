package com.utp.Proyecto_ColegioToribio.controller;

import org.springframework.security.core.Authentication;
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
import com.utp.Proyecto_ColegioToribio.service.PerfilAcademicoService;

import jakarta.validation.Valid;

@Controller
public class CuentasController {

    private final CuentasEscolaresService cuentas;
    private final AdministrarCuentasService administracion;
    private final PerfilAcademicoService perfiles;

    public CuentasController(CuentasEscolaresService cuentas, AdministrarCuentasService administracion,
            PerfilAcademicoService perfiles) {
        this.cuentas = cuentas;
        this.administracion = administracion;
        this.perfiles = perfiles;
    }

    @GetMapping("/perfil")
    public String perfil(Authentication cuenta, Model modelo) {
        modelo.addAttribute("perfil", cuentas.perfil(cuenta.getName()));
        completarPerfil(cuenta, modelo);
        return "pages/perfil";
    }

    @PostMapping("/perfil")
    public String actualizar(@Valid @ModelAttribute("perfil") PerfilForm perfil, BindingResult errores,
            Authentication cuenta, Model modelo) {
        if (errores.hasErrors()) {
            completarPerfil(cuenta, modelo);
            return "pages/perfil";
        }
        cuentas.actualizarPerfil(cuenta.getName(), perfil);
        return "redirect:/perfil?guardado";
    }

    private void completarPerfil(Authentication cuenta, Model modelo) {
        String correo = cuenta.getName();
        modelo.addAttribute("correo", correo);
        for (var autoridad : cuenta.getAuthorities()) {
            switch (autoridad.getAuthority()) {
                case "ROLE_ALUMNO" -> modelo.addAttribute("perfilAlumno", perfiles.alumno(correo));
                case "ROLE_DOCENTE" -> modelo.addAttribute("perfilDocente", perfiles.docente(correo));
                default -> { }
            }
        }
    }

    @GetMapping("/admin/usuarios")
    public String usuarios(Model modelo) {
        modelo.addAttribute("cuentas", cuentas.listar());
        modelo.addAttribute("roles", administracion.roles());
        return "admin/usuarios";
    }

    @PostMapping("/perfil/clave")
    public String cambiarClave(@RequestParam String actual, @RequestParam String nueva,
            @RequestParam String confirmar, Authentication cuenta,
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
