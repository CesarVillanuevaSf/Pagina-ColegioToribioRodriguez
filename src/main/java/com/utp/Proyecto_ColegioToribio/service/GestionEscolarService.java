package com.utp.Proyecto_ColegioToribio.service;

import java.util.List;
import org.springframework.stereotype.Service;
import com.utp.Proyecto_ColegioToribio.repository.GestionEscolarRepository;
import com.utp.Proyecto_ColegioToribio.repository.GestionEscolarRepository.Docente;

@Service
public class GestionEscolarService {
    private final GestionEscolarRepository gestion;

    public GestionEscolarService(GestionEscolarRepository gestion) {
        this.gestion = gestion;
    }

    public List<Docente> docentes() {
        return gestion.docentes();
    }
}
