package com.utp.Proyecto_ColegioToribio.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;

import com.utp.Proyecto_ColegioToribio.repository.PerfilAcademicoRepository;
import com.utp.Proyecto_ColegioToribio.repository.PerfilAcademicoRepository.Alumno;
import com.utp.Proyecto_ColegioToribio.repository.PerfilAcademicoRepository.CursoDocente;
import com.utp.Proyecto_ColegioToribio.repository.PerfilAcademicoRepository.Docente;
import com.utp.Proyecto_ColegioToribio.repository.PerfilAcademicoRepository.Lectura;

@Service
public class PerfilAcademicoService {

    private final PerfilAcademicoRepository perfiles;

    public PerfilAcademicoService(PerfilAcademicoRepository perfiles) {
        this.perfiles = perfiles;
    }

    public PerfilAlumno alumno(String correo) {
        int anio = LocalDate.now(ZoneId.of("America/Lima")).getYear();
        return new PerfilAlumno(perfiles.alumno(correo).orElse(null), anio,
                perfiles.cursosAlumno(correo, anio), perfiles.lecturas(correo));
    }

    public PerfilDocente docente(String correo) {
        int anio = LocalDate.now(ZoneId.of("America/Lima")).getYear();
        return new PerfilDocente(perfiles.docente(correo).orElse(null), anio, perfiles.cursosDocente(correo, anio));
    }

    public record PerfilAlumno(Alumno datos, int anio, List<String> cursos, List<Lectura> lecturas) {
    }

    public record PerfilDocente(Docente datos, int anio, List<CursoDocente> cursos) {
    }
}
