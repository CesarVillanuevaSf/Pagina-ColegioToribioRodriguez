package com.utp.Proyecto_ColegioToribio.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class ContactoInstitucional {

    private final String correo;
    private final String whatsapp;

    public ContactoInstitucional(@Value("${colegio.contacto.correo-director:}") String correo,
            @Value("${colegio.contacto.whatsapp:}") String whatsapp) {
        String correoLimpio = correo.strip();
        this.correo = correoLimpio.matches("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}") ? correoLimpio : "";
        String numero = whatsapp.replaceAll("[+() .-]", "");
        this.whatsapp = numero.matches("[1-9][0-9]{7,14}") ? numero : "";
    }

    @ModelAttribute("contactoDirector")
    public String correo() {
        return correo;
    }

    @ModelAttribute("contactoWhatsapp")
    public String whatsapp() {
        return whatsapp;
    }
}
