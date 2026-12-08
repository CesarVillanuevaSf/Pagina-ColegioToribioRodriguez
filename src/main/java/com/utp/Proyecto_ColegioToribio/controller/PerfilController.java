package com.utp.Proyecto_ColegioToribio.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller 
public class PerfilController {
    
    @GetMapping("/login")
    public String mostrarLogin() {
        return "pages/login";
    }
    
}
