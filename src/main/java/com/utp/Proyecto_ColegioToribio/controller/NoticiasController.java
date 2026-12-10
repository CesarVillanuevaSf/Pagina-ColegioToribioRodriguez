package com.utp.Proyecto_ColegioToribio.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.utp.Proyecto_ColegioToribio.dto.PublicacionForm;
import com.utp.Proyecto_ColegioToribio.repository.PublicacionRepository;
import com.utp.Proyecto_ColegioToribio.repository.PublicacionRepository.Publicacion;
import com.utp.Proyecto_ColegioToribio.service.PublicacionService;

import jakarta.validation.Valid;

@Controller
public class NoticiasController {

    private static final int TAMANIO_PAGINA = 9;
    private final PublicacionRepository publicaciones;
    private final PublicacionService servicio;

    public NoticiasController(PublicacionRepository publicaciones, PublicacionService servicio) {
        this.publicaciones = publicaciones;
        this.servicio = servicio;
    }

    @GetMapping({"/", "/invitados"})
    public String portada(Model modelo) {
        var diapositivas = publicaciones.anuncios().stream().flatMap(aviso -> {
            var fotos = publicaciones.imagenes(aviso.id());
            return fotos.isEmpty() ? java.util.stream.Stream.of(new Diapositiva(aviso, null))
                    : fotos.stream().map(foto -> new Diapositiva(aviso, foto));
        }).toList();
        modelo.addAttribute("anuncios", diapositivas);
        modelo.addAttribute("vacantes", publicaciones.vacantes().stream().limit(3).toList());
        modelo.addAttribute("noticias", publicaciones.noticias(0, 3));
        return "index";
    }

    @GetMapping("/noticias")
    public String noticias(@RequestParam(defaultValue = "0") int pagina, Model modelo) {
        int indice = Math.max(0, pagina);
        var noticias = publicaciones.noticias((long) indice * TAMANIO_PAGINA, TAMANIO_PAGINA + 1);
        modelo.addAttribute("noticias", noticias.stream().limit(TAMANIO_PAGINA).toList());
        modelo.addAttribute("pagina", indice);
        modelo.addAttribute("siguiente", noticias.size() > TAMANIO_PAGINA);
        return "pages/noticias";
    }

    @GetMapping("/noticias/{id}")
    public String noticia(@PathVariable int id, Model modelo) {
        modelo.addAttribute("publicacion", buscarPublicacion(id));
        modelo.addAttribute("imagenes", publicaciones.imagenes(id));
        return "pages/noticia";
    }

    @GetMapping("/noticias/imagen/{id}")
    public ResponseEntity<byte[]> imagen(@PathVariable int id) {
        return publicaciones.imagen(id)
                .map(bytes -> ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).body(bytes))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/vacantes")
    public String vacantes(Model modelo) {
        modelo.addAttribute("vacantes", publicaciones.vacantes());
        return "pages/vacantes";
    }

    @GetMapping("/admin/noticias")
    public String administrar(Model modelo) {
        modelo.addAttribute("formulario", new PublicacionForm("", "", PublicacionForm.Tipo.NOTICIA));
        return formulario(modelo);
    }

    @PostMapping("/admin/noticias")
    public String publicar(@Valid @ModelAttribute("formulario") PublicacionForm formulario,
            BindingResult errores, @RequestParam(required = false) List<MultipartFile> fotos, Model modelo) {
        if (errores.hasErrors()) {
            return formulario(modelo);
        }
        try {
            int id = servicio.publicar(formulario, fotos == null ? List.of() : fotos);
            return "redirect:/noticias/" + id;
        } catch (IllegalArgumentException error) {
            errores.reject("fotos", error.getMessage());
            return formulario(modelo);
        }
    }

    @GetMapping("/admin/noticias/{id}/editar")
    public String editar(@PathVariable int id, Model modelo) {
        var publicacion = buscarPublicacion(id);
        modelo.addAttribute("formulario", new PublicacionForm(
                publicacion.titulo(), publicacion.contenido(), publicacion.tipo()));
        return formularioEdicion(id, modelo);
    }

    @PostMapping("/admin/noticias/{id}/editar")
    public String guardarEdicion(@PathVariable int id,
            @Valid @ModelAttribute("formulario") PublicacionForm formulario, BindingResult errores,
            @RequestParam(required = false) List<MultipartFile> fotos, Model modelo, RedirectAttributes aviso) {
        if (errores.hasErrors()) {
            return formularioEdicion(id, modelo);
        }
        try {
            servicio.actualizar(id, formulario, fotos == null ? List.of() : fotos);
        } catch (IllegalArgumentException error) {
            errores.reject("fotos", error.getMessage());
            return formularioEdicion(id, modelo);
        }
        aviso.addFlashAttribute("aviso", "Publicación actualizada.");
        return "redirect:/admin/noticias#recientes";
    }

    @GetMapping("/admin/noticias/{id}/eliminar")
    public String confirmarEliminacion(@PathVariable int id, Model modelo) {
        modelo.addAttribute("publicacion", buscarPublicacion(id));
        return "admin/eliminar-publicacion";
    }

    @PostMapping("/admin/noticias/{id}/eliminar")
    public String eliminar(@PathVariable int id, RedirectAttributes aviso) {
        servicio.eliminar(id);
        aviso.addFlashAttribute("aviso", "Publicación eliminada.");
        return "redirect:/admin/noticias#recientes";
    }

    private Publicacion buscarPublicacion(int id) {
        return publicaciones.buscar(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private String formularioEdicion(int id, Model modelo) {
        modelo.addAttribute("idEdicion", id);
        modelo.addAttribute("fotosActuales", publicaciones.imagenes(id));
        return formulario(modelo);
    }

    @PostMapping("/admin/carrusel")
    public String publicarAnuncio(@Valid @ModelAttribute PublicacionForm formulario, BindingResult errores,
            @RequestParam(required = false) List<MultipartFile> fotos, RedirectAttributes aviso) {
        if (errores.hasErrors()) {
            aviso.addFlashAttribute("errorCarrusel", "Escribe un título y un texto para el anuncio.");
        } else if (fotos == null || fotos.stream().allMatch(MultipartFile::isEmpty)) {
            aviso.addFlashAttribute("errorCarrusel", "Selecciona al menos una imagen.");
        } else {
            try {
                servicio.publicar(new PublicacionForm(formulario.titulo(), formulario.contenido(),
                        PublicacionForm.Tipo.AVISO), fotos);
                aviso.addFlashAttribute("avisoCarrusel", "Anuncio publicado en la portada.");
            } catch (IllegalArgumentException error) {
                aviso.addFlashAttribute("errorCarrusel", error.getMessage());
            }
        }
        return "redirect:/admin/dashboard#carrusel-admin";
    }

    public record Diapositiva(Publicacion publicacion, Integer foto) {
    }

    private String formulario(Model modelo) {
        modelo.addAttribute("publicaciones", publicaciones.recientes());
        return "admin/noticias";
    }
}
