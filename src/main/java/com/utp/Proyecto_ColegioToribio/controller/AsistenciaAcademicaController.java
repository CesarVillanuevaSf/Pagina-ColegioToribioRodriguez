package com.utp.Proyecto_ColegioToribio.controller;

import java.security.Principal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.utp.Proyecto_ColegioToribio.repository.AsistenciaAcademicaRepository;
import com.utp.Proyecto_ColegioToribio.repository.AsistenciaAcademicaRepository.Filtro;
import com.utp.Proyecto_ColegioToribio.service.AsistenciaAcademicaService;

@Controller
public class AsistenciaAcademicaController {
    private static final int TAMANO = 40;
    private final AsistenciaAcademicaService asistencia;
    private final AsistenciaAcademicaRepository repo;

    public AsistenciaAcademicaController(AsistenciaAcademicaService asistencia, AsistenciaAcademicaRepository repo) {
        this.asistencia = asistencia;
        this.repo = repo;
    }

    @GetMapping("/asistencia")
    public String historial(@ModelAttribute("f") Filtro filtro, @RequestParam(defaultValue="0") int pagina,
            Principal cuenta, HttpServletRequest request, Model modelo) {
        boolean docente = request.isUserInRole("DOCENTE");
        String alcance = docente ? "DOCENTE" : request.isUserInRole("ALUMNO") ? "ALUMNO" : "GLOBAL";
        Filtro aplicado = new Filtro(filtro.curso(), docente ? filtro.aula() : null,
                filtro.desde(), filtro.hasta(), null, null, null);
        int indice = Math.clamp(pagina, 0, 10000);
        var filas = aplicado.fechasValidas()
                ? repo.historial(alcance, cuenta.getName(), aplicado, indice * TAMANO, TAMANO + 1) : List.of();
        modelo.addAttribute("registros", filas.stream().limit(TAMANO).toList());
        modelo.addAttribute("totales", aplicado.fechasValidas() ? repo.totales(alcance, cuenta.getName(), aplicado) : List.of());
        modelo.addAttribute("docente", docente);
        modelo.addAttribute("cursos", repo.cursos());
        modelo.addAttribute("asignaciones", docente ? asistencia.asignaciones(cuenta.getName()).stream()
                .collect(java.util.stream.Collectors.toMap(a -> a.aula(), a -> a, (a, b) -> a,
                        java.util.LinkedHashMap::new)).values() : List.of());
        modelo.addAttribute("pagina", indice);
        modelo.addAttribute("siguiente", filas.size() > TAMANO && indice < 10000);
        return "pages/asistencia";
    }

    @GetMapping("/asistencia/registrar")
    public String formulario(@RequestParam(required=false) Integer asignacion,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate fecha,
            Principal cuenta, Model modelo) {
        LocalDate dia = fecha == null ? asistencia.hoy() : fecha;
        preparar(modelo, cuenta, asignacion, dia);
        if (asignacion != null) {
            try {
                modelo.addAttribute("plan", asistencia.plan(cuenta.getName(), asignacion, dia));
            } catch (IllegalArgumentException e) {
                modelo.addAttribute("error", e.getMessage());
            }
        }
        return "pages/registrar-asistencia";
    }

    @PostMapping("/asistencia/registrar")
    public String guardar(@RequestParam int asignacion,
            @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam boolean editar, @RequestParam List<Integer> alumno,
            @RequestParam List<String> estado, HttpServletRequest request, Principal cuenta,
            Model modelo, RedirectAttributes redirect) {
        var observaciones = Arrays.asList(request.getParameterValues("observacion") == null
                ? new String[0] : request.getParameterValues("observacion"));
        try {
            asistencia.guardar(cuenta.getName(), asignacion, fecha, editar, alumno, estado, observaciones);
        } catch (IllegalArgumentException | org.springframework.dao.DataAccessException e) {
            formulario(asignacion, fecha, cuenta, modelo);
            modelo.addAttribute("error", e instanceof IllegalArgumentException ? e.getMessage()
                    : "No se pudo guardar la jornada. Revisa los datos y vuelve a intentarlo.");
            if (alumno.size() == estado.size() && alumno.size() == observaciones.size()) {
                var cambios = new java.util.HashMap<Integer, com.utp.Proyecto_ColegioToribio.repository.AsistenciaAcademicaRepository.Cambio>();
                for (int i = 0; i < alumno.size(); i++) {
                    cambios.put(alumno.get(i), new com.utp.Proyecto_ColegioToribio.repository.AsistenciaAcademicaRepository.Cambio(
                            alumno.get(i), estado.get(i), observaciones.get(i)));
                }
                modelo.addAttribute("cambios", cambios);
            }
            return "pages/registrar-asistencia";
        }
        redirect.addFlashAttribute("guardado", editar ? "Asistencia actualizada." : "Asistencia registrada.");
        return "redirect:/asistencia";
    }

    private void preparar(Model modelo, Principal cuenta, Integer asignacion, LocalDate fecha) {
        modelo.addAttribute("asignaciones", asistencia.asignaciones(cuenta.getName()));
        modelo.addAttribute("asignacion", asignacion);
        modelo.addAttribute("fecha", fecha);
        modelo.addAttribute("hoy", asistencia.hoy());
    }
}
