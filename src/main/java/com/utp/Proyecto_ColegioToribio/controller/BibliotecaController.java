package com.utp.Proyecto_ColegioToribio.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.utp.Proyecto_ColegioToribio.dto.LibroForm;
import com.utp.Proyecto_ColegioToribio.repository.BibliotecaRepository;
import com.utp.Proyecto_ColegioToribio.service.BibliotecaService;

@Controller
public class BibliotecaController {
    private static final int PAGINA = 24;
    private final BibliotecaRepository repo;
    private final BibliotecaService servicio;

    public BibliotecaController(BibliotecaRepository repo, BibliotecaService servicio) {
        this.repo = repo;
        this.servicio = servicio;
    }

    @GetMapping("/biblioteca")
    public String catalogo(@RequestParam(required = false) String titulo, @RequestParam(required = false) String autor,
            @RequestParam(required = false) Integer categoria, @RequestParam(defaultValue = "0") int pagina, Model model) {
        listado(model, titulo, autor, categoria, pagina, false);
        return "pages/biblioteca";
    }

    @GetMapping("/biblioteca/{id}")
    public String detalle(@PathVariable int id, Model model) {
        model.addAttribute("libro", servicio.libro(id, false));
        return "pages/libro";
    }

    @GetMapping("/biblioteca/{id}/visor")
    public String visor(@PathVariable int id, Model model) {
        model.addAttribute("libro", servicio.libro(id, false));
        return "pages/visor";
    }

    @PostMapping("/biblioteca/{id}/lectura")
    public ResponseEntity<byte[]> leer(@PathVariable int id, Principal cuenta) {
        byte[] bytes = servicio.leer(id, cuenta.getName());
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, org.springframework.http.ContentDisposition.inline()
                        .filename("libro.pdf").build().toString())
                .header("Content-Security-Policy", "sandbox; default-src 'none'; frame-ancestors 'self'")
                .body(bytes);
    }

    @GetMapping("/admin/biblioteca")
    public String administrar(@RequestParam(defaultValue = "0") int pagina, Model model) {
        listado(model, null, null, null, pagina, true);
        return "admin/biblioteca";
    }

    @GetMapping("/admin/biblioteca/nuevo")
    public String nuevo(Model modelo) {
        return formulario(modelo, null, new LibroForm("", "", "", null, null), null);
    }

    @GetMapping("/admin/biblioteca/{id}/editar")
    public String editar(@PathVariable int id, Model modelo) {
        var libro = servicio.libro(id, true);
        return formulario(modelo, id, new LibroForm(libro.titulo(), libro.autor(), libro.editorial(),
                libro.anio(), libro.categoriaId()), null);
    }

    @PostMapping({"/admin/biblioteca/nuevo", "/admin/biblioteca/{id}/editar"})
    public String guardar(@PathVariable(required = false) Integer id, @ModelAttribute("datos") LibroForm datos,
            @RequestParam(required = false) MultipartFile pdf, Principal cuenta, Model modelo, RedirectAttributes flash) {
        try {
            servicio.guardar(id, datos, pdf, cuenta.getName());
        } catch (IllegalArgumentException | org.springframework.dao.DataAccessException e) {
            return formulario(modelo, id, datos, e instanceof IllegalArgumentException ? e.getMessage()
                    : "No se pudo guardar el libro. Intenta nuevamente.");
        }
        flash.addFlashAttribute("aviso", id == null ? "Libro registrado." : "Libro actualizado.");
        return "redirect:/admin/biblioteca";
    }

    @GetMapping("/admin/biblioteca/{id}/archivar")
    public String confirmar(@PathVariable int id, Model modelo) {
        modelo.addAttribute("libro", servicio.libro(id, true));
        return "admin/archivar-libro";
    }

    @PostMapping("/admin/biblioteca/{id}/archivar")
    public String archivar(@PathVariable int id, Principal cuenta, RedirectAttributes flash) {
        servicio.archivar(id, cuenta.getName());
        flash.addFlashAttribute("aviso", "Libro archivado.");
        return "redirect:/admin/biblioteca";
    }

    private String formulario(Model modelo, Integer id, LibroForm datos, String error) {
        modelo.addAttribute("id", id);
        modelo.addAttribute("datos", datos);
        modelo.addAttribute("error", error);
        modelo.addAttribute("categorias", repo.categorias());
        return "admin/editar-libro";
    }

    private void listado(Model model, String titulo, String autor, Integer categoria, int pagina, boolean admin) {
        titulo = criterio(titulo);
        autor = criterio(autor);
        int indice = Math.clamp(pagina, 0, 10000);
        List<BibliotecaRepository.Libro> libros = repo.buscar(titulo, autor, categoria, admin, indice * PAGINA, PAGINA + 1);
        model.addAttribute("libros", libros.stream().limit(PAGINA).toList());
        model.addAttribute("categorias", repo.categorias());
        model.addAttribute("titulo", titulo);
        model.addAttribute("autor", autor);
        model.addAttribute("categoria", categoria);
        model.addAttribute("pagina", indice);
        model.addAttribute("siguiente", libros.size() > PAGINA && indice < 10000);
    }

    private String criterio(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        texto = texto.strip();
        return texto.substring(0, Math.min(150, texto.length()));
    }
}
