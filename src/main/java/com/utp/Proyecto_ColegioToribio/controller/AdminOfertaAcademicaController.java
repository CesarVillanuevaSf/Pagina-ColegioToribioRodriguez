package com.utp.Proyecto_ColegioToribio.controller;

import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.utp.Proyecto_ColegioToribio.dto.AsignacionCursoForm;
import com.utp.Proyecto_ColegioToribio.dto.MatriculaForm;
import com.utp.Proyecto_ColegioToribio.repository.OfertaAcademicaRepository;
import com.utp.Proyecto_ColegioToribio.service.DocenteService;
import com.utp.Proyecto_ColegioToribio.service.OfertaAcademicaService;

import jakarta.validation.Valid;

@Controller
public class AdminOfertaAcademicaController {

    private final OfertaAcademicaService servicio;
    private final OfertaAcademicaRepository oferta;
    private final DocenteService docentes;

    public AdminOfertaAcademicaController(OfertaAcademicaService servicio, OfertaAcademicaRepository oferta,
            DocenteService docentes) {
        this.servicio = servicio;
        this.oferta = oferta;
        this.docentes = docentes;
    }

    @GetMapping("/admin/cursos")
    public String cursos(Model modelo) {
        modelo.addAttribute("formulario", new AsignacionCursoForm("", null, servicio.aulaInicial()));
        return mostrarCursos(modelo);
    }

    @PostMapping("/admin/cursos")
    public String asignar(@Valid @ModelAttribute("formulario") AsignacionCursoForm formulario,
            BindingResult errores, Model modelo, RedirectAttributes aviso) {
        if (!errores.hasErrors()) {
            try {
                servicio.asignar(formulario);
                aviso.addFlashAttribute("aviso", "Curso asignado a la sección.");
                return "redirect:/admin/cursos";
            } catch (IllegalArgumentException error) {
                errores.reject("curso", error.getMessage());
            } catch (ConcurrencyFailureException | DataIntegrityViolationException error) {
                errores.reject("curso", "La asignación cambió mientras guardabas. Revisa la lista e inténtalo de nuevo.");
            }
        }
        return mostrarCursos(modelo);
    }

    @GetMapping("/admin/matriculas")
    public String matriculas(Model modelo) {
        modelo.addAttribute("formulario", new MatriculaForm("", "", "", servicio.aulaInicial()));
        return mostrarMatriculas(null, modelo);
    }

    @GetMapping("/admin/matriculas/{id}/editar")
    public String editar(@PathVariable int id, Model modelo) {
        modelo.addAttribute("formulario", servicio.matricula(id));
        return mostrarMatriculas(id, modelo);
    }

    @PostMapping({"/admin/matriculas", "/admin/matriculas/{id}/editar"})
    public String matricular(@PathVariable(required = false) Integer id,
            @Valid @ModelAttribute("formulario") MatriculaForm formulario, BindingResult errores,
            Model modelo, RedirectAttributes aviso) {
        if (!errores.hasErrors()) {
            try {
                servicio.matricular(id, formulario);
                aviso.addFlashAttribute("aviso", id == null ? "Alumno matriculado." : "Matrícula actualizada.");
                return "redirect:/admin/matriculas";
            } catch (IllegalArgumentException error) {
                errores.reject("matricula", error.getMessage());
            } catch (DataIntegrityViolationException error) {
                errores.reject("matricula", "El código de alumno ya existe o el registro no es válido.");
            } catch (ConcurrencyFailureException error) {
                errores.reject("matricula", "La matrícula cambió mientras guardabas. Inténtalo de nuevo.");
            }
        }
        return mostrarMatriculas(id, modelo);
    }

    private String mostrarCursos(Model modelo) {
        modelo.addAttribute("docentes", docentes.docentes());
        modelo.addAttribute("cursos", oferta.cursos());
        modelo.addAttribute("asignaciones", oferta.asignaciones());
        return "admin/cursos";
    }

    private String mostrarMatriculas(Integer id, Model modelo) {
        modelo.addAttribute("idMatricula", id);
        modelo.addAttribute("matriculas", oferta.matriculas());
        return "admin/matriculas";
    }
}
