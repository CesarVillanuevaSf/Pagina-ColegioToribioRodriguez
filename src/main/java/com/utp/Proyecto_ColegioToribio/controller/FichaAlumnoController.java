package com.utp.Proyecto_ColegioToribio.controller;

import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import com.utp.Proyecto_ColegioToribio.repository.FichaAlumnoRepository;
import com.utp.Proyecto_ColegioToribio.service.AsistenciaAcademicaService;

@Controller
public class FichaAlumnoController {
    private final FichaAlumnoRepository fichas;
    private final AsistenciaAcademicaService asistencia;

    public FichaAlumnoController(FichaAlumnoRepository fichas, AsistenciaAcademicaService asistencia) {
        this.fichas = fichas;
        this.asistencia = asistencia;
    }

    @GetMapping("/alumnos")
    public String buscar(@RequestParam(required=false) Integer aula, @RequestParam(defaultValue="") String q,
            @RequestParam(defaultValue="0") int pagina, Principal cuenta, Model modelo) {
        q = q.strip();
        q = q.substring(0,Math.min(100,q.length()));
        int indice = Math.clamp(pagina,0,10000);
        var filas = fichas.buscar(cuenta.getName(),aula,q,indice * 40,41);
        modelo.addAttribute("aulas", asistencia.asignaciones(cuenta.getName()).stream()
                .collect(Collectors.toMap(a -> a.aula(), a -> a, (a,b) -> a, LinkedHashMap::new)).values());
        modelo.addAttribute("alumnos", filas.stream().limit(40).toList());
        modelo.addAttribute("q",q);
        modelo.addAttribute("aula",aula);
        modelo.addAttribute("pagina",indice);
        modelo.addAttribute("siguiente",filas.size() > 40 && indice < 10000);
        return "pages/alumnos";
    }

    @GetMapping("/alumnos/{id}")
    public String ficha(@PathVariable int id, Principal cuenta, Model modelo) {
        modelo.addAttribute("ficha", fichas.ficha(cuenta.getName(),id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
        modelo.addAttribute("resumen", fichas.resumen(cuenta.getName(),id));
        return "pages/ficha-alumno";
    }
}
