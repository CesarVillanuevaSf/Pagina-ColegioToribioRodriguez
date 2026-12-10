package com.utp.Proyecto_ColegioToribio.service;

import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.utp.Proyecto_ColegioToribio.dto.AsignacionCursoForm;
import com.utp.Proyecto_ColegioToribio.dto.AulaForm;
import com.utp.Proyecto_ColegioToribio.dto.MatriculaForm;
import com.utp.Proyecto_ColegioToribio.repository.OfertaAcademicaRepository;

@Service
public class OfertaAcademicaService {

    private final OfertaAcademicaRepository oferta;
    private final DocenteService docentes;

    public OfertaAcademicaService(OfertaAcademicaRepository oferta, DocenteService docentes) {
        this.oferta = oferta;
        this.docentes = docentes;
    }

    public AulaForm aulaInicial() {
        return new AulaForm(null, null, null, LocalDate.now(ZoneId.of("America/Lima")).getYear());
    }

    public MatriculaForm matricula(int id) {
        return oferta.matricula(id, aulaInicial())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void matricular(Integer id, MatriculaForm formulario) {
        if (id != null) {
            matricula(id);
        }
        int aula = oferta.aula(formulario.aula());
        if (id == null) {
            oferta.registrar(formulario, aula);
        } else {
            oferta.actualizar(id, formulario, aula);
        }
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void asignar(AsignacionCursoForm formulario) {
        docentes.ficha(formulario.docente());
        int aula = oferta.aula(formulario.aula());
        int curso = oferta.curso(formulario.curso().strip());
        if (!oferta.asignar(curso, formulario.docente(), aula)) {
            throw new IllegalArgumentException("El curso ya tiene un docente asignado para esa sección y año.");
        }
    }
}
