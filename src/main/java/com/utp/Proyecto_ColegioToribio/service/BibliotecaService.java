package com.utp.Proyecto_ColegioToribio.service;

import java.io.IOException;
import java.time.Year;
import java.time.ZoneId;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.utp.Proyecto_ColegioToribio.repository.AsistenciaAcademicaRepository;
import com.utp.Proyecto_ColegioToribio.repository.BibliotecaRepository;
import com.utp.Proyecto_ColegioToribio.repository.BibliotecaRepository.Libro;

@Service
public class BibliotecaService {
    private final BibliotecaRepository biblioteca;
    private final ArchivoBibliotecaService archivos;
    private final AsistenciaAcademicaRepository auditoria;

    public BibliotecaService(BibliotecaRepository biblioteca, ArchivoBibliotecaService archivos,
            AsistenciaAcademicaRepository auditoria) {
        this.biblioteca = biblioteca;
        this.archivos = archivos;
        this.auditoria = auditoria;
    }

    public Libro libro(int id, boolean admin) {
        return biblioteca.libro(id).filter(l -> admin || l.estado().equals("activo"))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Libro no disponible"));
    }

    @Transactional
    public void guardar(Integer id, Datos datos, MultipartFile archivo, String actor) {
        String titulo = normalizar(datos.titulo(),150,"título");
        String autor = normalizar(datos.autor(),100,"autor");
        String editorial = normalizar(datos.editorial(),100,"editorial");
        if (datos.anio() == null || datos.anio() < 1 || datos.anio() > Year.now(ZoneId.of("America/Lima")).getValue() + 1) {
            throw new IllegalArgumentException("Ingresa un año de publicación válido.");
        }
        if (datos.categoria() == null || biblioteca.categorias().stream().noneMatch(c -> c.id() == datos.categoria())) {
            throw new IllegalArgumentException("Selecciona una categoría registrada.");
        }
        biblioteca.bloquearEscritura();
        Libro actual = id == null ? null : libro(id, true);
        if (biblioteca.duplicado(titulo, autor, id)) {
            throw new IllegalArgumentException("Ya existe un libro con ese título y autor.");
        }
        boolean nuevoPdf = archivo != null && !archivo.isEmpty();
        if (!nuevoPdf && (actual == null || actual.archivo() == null)) {
            throw new IllegalArgumentException("Adjunta el PDF para habilitar la lectura del libro.");
        }
        String clave = nuevoPdf ? almacenar(archivo) : null;
        int referencia = biblioteca.guardar(id, titulo, autor, editorial, datos.anio(), datos.categoria(), clave);
        auditoria.auditar(actor, id == null ? "LIBRO_REGISTRADO" : "LIBRO_EDITADO", referencia);
    }

    private String almacenar(MultipartFile archivo) {
        try {
            String clave = archivos.guardar(archivo);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int estado) {
                    if (estado == STATUS_ROLLED_BACK) {
                        archivos.descartar(clave);
                    }
                }
            });
            return clave;
        } catch (IOException e) {
            throw new IllegalArgumentException("No se pudo guardar el PDF. Intenta nuevamente.", e);
        }
    }

    @Transactional
    public void archivar(int id, String actor) {
        biblioteca.bloquearEscritura();
        if ("activo".equals(libro(id, true).estado())) {
            biblioteca.archivar(id);
            auditoria.auditar(actor, "LIBRO_ARCHIVADO", id);
        }
    }

    @Transactional
    public byte[] leer(int id, String correo) {
        byte[] pdf;
        try {
            pdf = archivos.leer(libro(id, false).archivo());
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "PDF no disponible", e);
        }
        if (!biblioteca.registrarLectura(id, correo)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Libro no disponible");
        }
        return pdf;
    }

    private String normalizar(String valor, int max, String campo) {
        valor = Objects.toString(valor, "").strip();
        if (valor.isBlank() || valor.length() > max) {
            throw new IllegalArgumentException("Revisa el campo " + campo + ".");
        }
        return valor;
    }

    public record Datos(String titulo, String autor, String editorial, Integer anio, Integer categoria) {}
}
