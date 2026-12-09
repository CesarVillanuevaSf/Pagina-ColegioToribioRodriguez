package com.utp.Proyecto_ColegioToribio.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.utp.Proyecto_ColegioToribio.dto.LibroForm;
import com.utp.Proyecto_ColegioToribio.repository.GestionEscolarRepository;
import com.utp.Proyecto_ColegioToribio.repository.GestionEscolarRepository.Docente;
import com.utp.Proyecto_ColegioToribio.repository.GestionEscolarRepository.Libro;

@Service
public class GestionEscolarService {

    private final GestionEscolarRepository gestion;

    public GestionEscolarService(GestionEscolarRepository gestion) {
        this.gestion = gestion;
    }

    public List<Docente> docentes() {
        return gestion.docentes();
    }

    public List<Libro> libros() {
        return gestion.libros();
    }

    public void crearLibro(LibroForm libro) {
        gestion.crearLibro(libro);
    }

    public void archivarLibro(int id) {
        gestion.archivarLibro(id);
    }
}
