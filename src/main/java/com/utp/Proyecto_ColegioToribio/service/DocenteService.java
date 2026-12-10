package com.utp.Proyecto_ColegioToribio.service;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.utp.Proyecto_ColegioToribio.dto.DocenteForm;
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
    public DocenteForm ficha(int id) {
        return repositorio.buscar(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public void guardar(Integer id, DocenteForm docente) {
        try {
            if (id == null) {
                repositorio.crear(docente);
            } else {
                ficha(id);
                repositorio.actualizar(id, docente);
            }
        } catch (DataIntegrityViolationException error) {
            throw new IllegalArgumentException("Ya existe una ficha con ese DNI o correo.", error);
        }
    }
}
