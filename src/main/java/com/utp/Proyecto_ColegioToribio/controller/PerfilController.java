package com.utp.Proyecto_ColegioToribio.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import java.security.Principal;
import org.springframework.ui.Model;


@Controller 
public class PerfilController {
    
    @GetMapping("/login")
    public String mostrarLogin() {
        return "pages/login";
    }
    @GetMapping("/panel")
    public String mostrarPanel(Principal principal,Model model) {
        model.addAttribute("correoUsuario", principal.getName());
        return "pages/panel";
    }
    
}
