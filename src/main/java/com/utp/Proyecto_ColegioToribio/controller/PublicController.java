package com.utp.Proyecto_ColegioToribio.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PublicController {

    @GetMapping("/nosotros")
    public String nosotros() {
        return "pages/nosotros";
    }

    @GetMapping("/servicios")
    public String servicios() {
        return "pages/servicios";
    }

    @GetMapping("/contacto")
    public String contacto() {
        return "pages/contacto";
    }
}
