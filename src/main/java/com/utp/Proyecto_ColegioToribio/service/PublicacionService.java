package com.utp.Proyecto_ColegioToribio.service;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.imageio.ImageIO;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.utp.Proyecto_ColegioToribio.dto.PublicacionForm;
import com.utp.Proyecto_ColegioToribio.repository.PublicacionRepository;

@Service
public class PublicacionService {

    private static final int MAX_ARCHIVOS = 4;
    private static final long MAX_BYTES = 3L * 1024 * 1024;
    private static final long MAX_PIXELES = 12_000_000L;
    private static final int LADO_SALIDA = 1600;

    private final PublicacionRepository publicaciones;

    public PublicacionService(PublicacionRepository publicaciones) {
        this.publicaciones = publicaciones;
    }

    @Transactional
    public int publicar(PublicacionForm formulario, List<MultipartFile> archivos) {
        return publicaciones.guardar(formulario, prepararImagenes(archivos));
    }

    @Transactional
    public void actualizar(int id, PublicacionForm formulario, List<MultipartFile> archivos) {
        if (!publicaciones.actualizar(id, formulario, prepararImagenes(archivos))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    public void eliminar(int id) {
        if (!publicaciones.eliminar(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    private List<byte[]> prepararImagenes(List<MultipartFile> archivos) {
        List<byte[]> imagenes = new ArrayList<>();
        for (MultipartFile archivo : archivos) {
            if (archivo.isEmpty()) {
                continue;
            }
            if (imagenes.size() >= MAX_ARCHIVOS) {
                throw new IllegalArgumentException("Puedes adjuntar hasta cuatro imágenes.");
            }
            imagenes.add(prepararImagen(archivo));
        }
        return imagenes;
    }

    private byte[] prepararImagen(MultipartFile archivo) {
        if (archivo.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("Cada imagen puede pesar hasta 3 MB.");
        }
        try (var flujo = archivo.getInputStream(); var entrada = ImageIO.createImageInputStream(flujo)) {
            if (entrada == null) {
                throw new IllegalArgumentException("Adjunta imágenes JPG o PNG válidas.");
            }
            var lectores = ImageIO.getImageReaders(entrada);
            if (!lectores.hasNext()) {
                throw new IllegalArgumentException("Adjunta imágenes JPG o PNG válidas.");
            }
            var lector = lectores.next();
            try {
                String formato = lector.getFormatName().toLowerCase(Locale.ROOT);
                if (!formato.equals("jpeg") && !formato.equals("png")) {
                    throw new IllegalArgumentException("Solo se aceptan imágenes JPG y PNG.");
                }
                lector.setInput(entrada, true, true);
                int ancho = lector.getWidth(0);
                int alto = lector.getHeight(0);
                if ((long) ancho * alto > MAX_PIXELES) {
                    throw new IllegalArgumentException("Cada imagen puede tener hasta 12 megapíxeles.");
                }
                double escala = Math.min(1.0, (double) LADO_SALIDA / Math.max(ancho, alto));
                var salida = new BufferedImage(Math.max(1, (int) (ancho * escala)),
                        Math.max(1, (int) (alto * escala)), BufferedImage.TYPE_INT_RGB);
                var graficos = salida.createGraphics();
                try {
                    graficos.drawImage(lector.read(0), 0, 0, salida.getWidth(), salida.getHeight(), Color.WHITE, null);
                } finally {
                    graficos.dispose();
                }
                var bytes = new ByteArrayOutputStream();
                ImageIO.write(salida, "jpeg", bytes);
                return bytes.toByteArray();
            } finally {
                lector.dispose();
            }
        } catch (IOException error) {
            throw new IllegalArgumentException("No se pudo abrir una de las imágenes.", error);
        }
    }
}
