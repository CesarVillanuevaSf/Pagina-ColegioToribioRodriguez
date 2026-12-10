package com.utp.Proyecto_ColegioToribio.controller;

import java.security.Principal;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.utp.Proyecto_ColegioToribio.service.AdministrarCuentasService;

@Controller
public class AdminCuentasController {
    private final AdministrarCuentasService cuentas;

    public AdminCuentasController(AdministrarCuentasService cuentas) {
        this.cuentas = cuentas;
    }

    @PostMapping("/admin/usuarios/nuevo")
    public String nuevo(@RequestParam String nombre, @RequestParam String correo, @RequestParam String rol,
            @RequestParam String clave, Principal actor, RedirectAttributes flash) {
        try {
            cuentas.aprovisionar(correo,nombre,rol,clave,actor.getName());
            flash.addFlashAttribute("aviso","Cuenta creada.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error",e.getMessage());
        } catch (DataIntegrityViolationException e) {
            flash.addFlashAttribute("error","El correo ya existe o el registro no es válido.");
        }
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/admin/usuarios/{id}")
    public String actualizar(@PathVariable int id, @RequestParam String rol,
            @RequestParam(defaultValue="false") boolean activa, @RequestParam(required=false) String clave,
            Principal actor, RedirectAttributes flash) {
        try {
            cuentas.actualizar(id,rol,activa,clave,actor.getName());
            flash.addFlashAttribute("aviso","Cuenta actualizada.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error",e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/admin/usuarios/{id}/vincular")
    public String vincular(@PathVariable int id, @RequestParam String identificador,
            Principal actor, RedirectAttributes flash) {
        try {
            cuentas.vincular(id,identificador,actor.getName());
            flash.addFlashAttribute("aviso","Perfil académico vinculado.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error",e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }
}
