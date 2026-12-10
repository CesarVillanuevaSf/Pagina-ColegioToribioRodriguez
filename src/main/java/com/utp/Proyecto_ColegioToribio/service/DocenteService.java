package com.utp.Proyecto_ColegioToribio.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.utp.Proyecto_ColegioToribio.repository.DocenteRepository;
import com.utp.Proyecto_ColegioToribio.repository.DocenteRepository.Docente;

@Service
public class DocenteService {

    private final DocenteRepository repositorio;

    public DocenteService(DocenteRepository repositorio) {
        this.repositorio = repositorio;
    }

    public List<Docente> docentes() {
        return repositorio.docentes();
    }
}
