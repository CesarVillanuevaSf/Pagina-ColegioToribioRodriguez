package com.utp.Proyecto_ColegioToribio.config;

import java.io.Console;
import java.util.Arrays;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnNotWebApplication;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.utp.Proyecto_ColegioToribio.service.AdministrarCuentasService;

@Component
@Profile("aprovisionar")
@ConditionalOnNotWebApplication
public class PrimerAdministrador implements ApplicationRunner {
    private final AdministrarCuentasService cuentas;

    public PrimerAdministrador(AdministrarCuentasService cuentas) {
        this.cuentas = cuentas;
    }

    @Override
    public void run(ApplicationArguments args) {
        Console terminal = System.console();
        if (terminal == null) {
            throw new IllegalStateException("Ejecuta el aprovisionamiento desde una terminal interactiva.");
        }
        String correo = terminal.readLine("Correo institucional: ");
        String nombre = terminal.readLine("Nombre visible: ");
        char[] contraseña = terminal.readPassword("Contraseña: ");
        char[] confirmar = terminal.readPassword("Repite la contraseña: ");
        try {
            if (correo == null || nombre == null || contraseña == null || !Arrays.equals(contraseña,confirmar)) {
                throw new IllegalArgumentException("Los datos o la confirmación no son válidos.");
            }
            cuentas.aprovisionar(correo,nombre,"ADMIN",new String(contraseña),"aprovisionamiento");
            terminal.printf("Cuenta creada.%n");
        } finally {
            if (contraseña != null) Arrays.fill(contraseña,'\0');
            if (confirmar != null) Arrays.fill(confirmar,'\0');
        }
    }
}
