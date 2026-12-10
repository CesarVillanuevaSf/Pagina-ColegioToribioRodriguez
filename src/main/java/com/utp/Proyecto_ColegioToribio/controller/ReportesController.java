package com.utp.Proyecto_ColegioToribio.controller;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.core.env.Environment;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.utp.Proyecto_ColegioToribio.repository.AsistenciaAcademicaRepository;
import com.utp.Proyecto_ColegioToribio.repository.AsistenciaAcademicaRepository.Consolidado;
import com.utp.Proyecto_ColegioToribio.repository.AsistenciaAcademicaRepository.Filtro;
import com.utp.Proyecto_ColegioToribio.repository.BibliotecaRepository;
import com.utp.Proyecto_ColegioToribio.repository.BibliotecaRepository.Conteo;
import com.utp.Proyecto_ColegioToribio.service.InformePdfService;

@Controller
public class ReportesController {
    private final AsistenciaAcademicaRepository asistencia;
    private final BibliotecaRepository biblioteca;
    private final InformePdfService pdf;
    private final Environment entorno;

    public ReportesController(AsistenciaAcademicaRepository asistencia, BibliotecaRepository biblioteca,
            InformePdfService pdf, Environment entorno) {
        this.asistencia = asistencia;
        this.biblioteca = biblioteca;
        this.pdf = pdf;
        this.entorno = entorno;
    }

    @GetMapping("/reportes/asistencia")
    public Object asistencia(@ModelAttribute("f") Filtro f, @RequestParam(defaultValue="false") boolean exportar,
            Model modelo, RedirectAttributes redirect) {
        if (mostrarPeriodoDemo(f.desde(), f.hasta())) {
            LocalDate hoy = LocalDate.now(java.time.ZoneId.of("America/Lima"));
            f = new Filtro(f.curso(), f.aula(), hoy.minusDays(29), hoy, f.nivel(), f.grado(), f.seccion());
            modelo.addAttribute("f", f);
        }
        boolean consultar = preparar(f.desde(),f.hasta(),modelo);
        modelo.addAttribute("cursos",asistencia.cursos());
        Filtro filtro = new Filtro(f.curso(), null, f.desde(), f.hasta(), texto(f.nivel()), f.grado(), texto(f.seccion()));
        List<Grupo> grupos = consultar ? agrupar(asistencia.consolidado(filtro)) : List.of();
        modelo.addAttribute("grupos",grupos);
        if (exportar && !grupos.isEmpty()) {
            var filas = new ArrayList<String>();
            filas.add("Período: " + f.desde() + " a " + f.hasta());
            grupos.forEach(g -> {
                filas.add(g.nombre());
                g.estados().forEach(e -> filas.add("  " + e.estado() + ": " + e.cantidad() + " (" + e.porcentaje() + "%)"));
            });
            try {
                return descargar("asistencia", "Reporte de asistencia", filas);
            } catch (IOException | IllegalArgumentException e) {
                falloExportacion(redirect, f.desde(), f.hasta());
                redirect.addAttribute("nivel",f.nivel()).addAttribute("grado",f.grado())
                        .addAttribute("seccion",f.seccion()).addAttribute("curso",f.curso());
                return "redirect:/reportes/asistencia";
            }
        }
        return "pages/reporte-asistencia";
    }

    @GetMapping("/reportes/biblioteca")
    public Object biblioteca(@ModelAttribute("f") FiltroBiblioteca f, @RequestParam(defaultValue="false") boolean exportar,
            Model modelo, RedirectAttributes redirect) {
        if (mostrarPeriodoDemo(f.desde(), f.hasta())) {
            LocalDate hoy = LocalDate.now(java.time.ZoneId.of("America/Lima"));
            f = new FiltroBiblioteca(hoy.minusDays(29), hoy, f.categoria());
            modelo.addAttribute("f", f);
        }
        boolean consultar = preparar(f.desde(),f.hasta(),modelo);
        modelo.addAttribute("categorias",biblioteca.categorias());
        long total = consultar ? biblioteca.total(f.desde(),f.hasta(),f.categoria()) : 0;
        List<Conteo> ranking = total > 0 ? biblioteca.ranking(f.desde(),f.hasta(),f.categoria()) : List.of();
        List<Conteo> categorias = total > 0 ? biblioteca.porCategoria(f.desde(),f.hasta(),f.categoria()) : List.of();
        modelo.addAttribute("total",total);
        modelo.addAttribute("ranking",ranking);
        modelo.addAttribute("porCategoria",categorias);
        if (exportar && total > 0) {
            var filas = new ArrayList<String>();
            filas.add("Período: " + f.desde() + " a " + f.hasta());
            filas.add("Total de lecturas: " + total);
            filas.add("");
            filas.add("Libros más consultados");
            ranking.forEach(x -> filas.add(x.nombre() + ": " + x.cantidad()));
            filas.add("");
            filas.add("Consultas por categoría");
            categorias.forEach(x -> filas.add(x.nombre() + ": " + x.cantidad()));
            try {
                return descargar("biblioteca", "Reporte de uso de biblioteca", filas);
            } catch (IOException | IllegalArgumentException e) {
                falloExportacion(redirect, f.desde(), f.hasta());
                redirect.addAttribute("categoria",f.categoria());
                return "redirect:/reportes/biblioteca";
            }
        }
        return "pages/reporte-biblioteca";
    }

    private boolean mostrarPeriodoDemo(LocalDate desde, LocalDate hasta) {
        return desde == null && hasta == null && entorno.matchesProfiles("demo & !prod");
    }

    private boolean preparar(LocalDate desde, LocalDate hasta, Model modelo) {
        if (desde == null && hasta == null) {
            return false;
        }
        if (desde == null || hasta == null || desde.getYear() < 1900 || hasta.getYear() > 9998 || desde.isAfter(hasta)
                || java.time.temporal.ChronoUnit.DAYS.between(desde,hasta) > 366) {
            modelo.addAttribute("error","Selecciona un rango válido de hasta 367 días.");
            return false;
        }
        modelo.addAttribute("consultado",true);
        return true;
    }

    private String texto(String valor) {
        return valor == null || valor.isBlank() ? null : valor.strip();
    }

    private List<Grupo> agrupar(List<Consolidado> filas) {
        var grupos = filas.stream().collect(Collectors.groupingBy(g -> new Etiqueta(g.nivel(),g.grado(),g.seccion(),g.curso()),
                LinkedHashMap::new,Collectors.toList()));
        return grupos.entrySet().stream().map(grupo -> {
            long total = grupo.getValue().stream().mapToLong(Consolidado::cantidad).sum();
            Map<String,Long> cantidades = grupo.getValue().stream().collect(Collectors.toMap(Consolidado::estado,Consolidado::cantidad));
            var estados = List.of("presente","tarde","ausente","justificado").stream().map(estado -> {
                long cantidad = cantidades.getOrDefault(estado,0L);
                return new Estado(estado,cantidad,String.format(Locale.ROOT,"%.1f",100.0 * cantidad / total));
            }).toList();
            return new Grupo(grupo.getKey().nombre(),estados);
        }).toList();
    }

    private void falloExportacion(RedirectAttributes redirect, LocalDate desde, LocalDate hasta) {
        redirect.addFlashAttribute("errorExportacion","No se pudo exportar el reporte. Puedes seguir consultándolo.");
        redirect.addAttribute("desde",desde).addAttribute("hasta",hasta);
    }

    private ResponseEntity<byte[]> descargar(String nombre, String titulo, List<String> filas) throws IOException {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,org.springframework.http.ContentDisposition.attachment()
                        .filename(nombre + ".pdf").build().toString())
                .body(pdf.crear(titulo,filas));
    }

    private record Etiqueta(String nivel,int grado,String seccion,String curso) {
        String nombre() { return nivel + " " + grado + " " + seccion + " | " + curso; }
    }
    public record Grupo(String nombre,List<Estado> estados) {}
    public record Estado(String estado,long cantidad,String porcentaje) {}
    public record FiltroBiblioteca(
            @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate desde,
            @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate hasta, Integer categoria) {}
}
