package com.utp.Proyecto_ColegioToribio.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ArchivoBibliotecaService {
    public static final int MAX_BYTES = 15 * 1024 * 1024;
    private final Path directorio;

    public ArchivoBibliotecaService(@Value("${colegio.biblioteca.directorio:./datos/biblioteca}") String directorio) {
        this.directorio = Path.of(directorio).toAbsolutePath().normalize();
    }

    public String guardar(MultipartFile archivo) throws IOException {
        if (archivo.getSize() < 8 || archivo.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("El PDF debe pesar como máximo 15 MB.");
        }
        byte[] contenido = archivo.getBytes();
        validarPdf(contenido);
        Files.createDirectories(directorio);
        String clave = UUID.randomUUID() + ".pdf";
        Path destino = ruta(clave);
        boolean creado = false;
        try (var salida = Files.newOutputStream(destino, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            creado = true;
            salida.write(contenido);
        } catch (IOException e) {
            if (creado) {
                try {
                    Files.deleteIfExists(destino);
                } catch (IOException errorLimpieza) {
                    e.addSuppressed(errorLimpieza);
                }
            }
            throw e;
        }
        return clave;
    }

    private void validarPdf(byte[] bytes) {
        if (bytes.length < 8 || bytes[0] != '%' || bytes[1] != 'P' || bytes[2] != 'D'
                || bytes[3] != 'F' || bytes[4] != '-') {
            throw new IllegalArgumentException("Adjunta un archivo PDF válido.");
        }
        try (var documento = org.apache.pdfbox.Loader.loadPDF(bytes)) {
            if (documento.isEncrypted() || documento.getNumberOfPages() == 0) {
                throw new IllegalArgumentException("El PDF debe tener páginas y estar disponible sin clave.");
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("No se pudo abrir el PDF.", e);
        }
    }

    public byte[] leer(String clave) throws IOException {
        Path archivo = ruta(clave);
        if (!Files.isRegularFile(archivo, LinkOption.NOFOLLOW_LINKS) || Files.size(archivo) > MAX_BYTES) {
            throw new IOException("Archivo no disponible");
        }
        try (var in = Files.newInputStream(archivo, LinkOption.NOFOLLOW_LINKS)) {
            byte[] bytes = in.readNBytes(MAX_BYTES + 1);
            if (bytes.length > MAX_BYTES) {
                throw new IOException("El archivo excede el tamaño permitido");
            }
            return bytes;
        }
    }

    public void descartar(String clave) {
        try {
            Files.deleteIfExists(ruta(clave));
        } catch (IOException e) {
            org.slf4j.LoggerFactory.getLogger(getClass()).warn("No se pudo limpiar un archivo sin referencia.", e);
        }
    }

    private Path ruta(String clave) throws IOException {
        if (clave == null || !clave.matches("[a-f0-9-]{36}[.]pdf")) {
            throw new IOException("Referencia de archivo no válida");
        }
        return directorio.resolve(clave);
    }
}
