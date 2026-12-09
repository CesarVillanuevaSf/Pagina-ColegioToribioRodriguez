package com.utp.Proyecto_ColegioToribio.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.utp.Proyecto_ColegioToribio.repository.RegistroAsistenciaRepository;
import com.utp.Proyecto_ColegioToribio.repository.RegistroAsistenciaRepository.Asignacion;

@Service
public class RegistroAsistenciaService {

    private final RegistroAsistenciaRepository registros;

    public RegistroAsistenciaService(RegistroAsistenciaRepository registros) {
        this.registros = registros;
    }

    public List<Asignacion> asignaciones(String correo, boolean administrador) {
        return registros.asignaciones(correo, administrador);
    }

    public void registrar(int asignacion, Estado estado, String correo, boolean administrador) {
        LocalDateTime ahora = LocalDateTime.now(ZoneId.of("America/Lima"));
        if (!registros.registrar(asignacion, estado.name().toLowerCase(Locale.ROOT), ahora, correo, administrador)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Asignación no disponible");
        }
    }

    public enum Estado {
        PRESENTE, AUSENTE, TARDE
    }
}
