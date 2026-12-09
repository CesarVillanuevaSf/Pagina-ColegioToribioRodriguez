package com.utp.Proyecto_ColegioToribio.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.utp.Proyecto_ColegioToribio.dto.PerfilForm;
import com.utp.Proyecto_ColegioToribio.repository.CuentasEscolaresRepository;
import com.utp.Proyecto_ColegioToribio.repository.CuentasEscolaresRepository.Cuenta;

@Service
public class CuentasEscolaresService {

    private final CuentasEscolaresRepository cuentas;

    public CuentasEscolaresService(CuentasEscolaresRepository cuentas) {
        this.cuentas = cuentas;
    }

    public PerfilForm perfil(String correo) {
        return cuentas.nombrePorCorreo(correo)
                .map(PerfilForm::new)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public void actualizarPerfil(String correo, PerfilForm perfil) {
        cuentas.cambiarNombre(correo, perfil.nombre().trim());
    }

    public List<Cuenta> listar() {
        return cuentas.listar();
    }
}
