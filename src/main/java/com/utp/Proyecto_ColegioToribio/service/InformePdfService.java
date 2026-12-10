package com.utp.Proyecto_ColegioToribio.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

@Service
public class InformePdfService {
    private static final Charset LATINO = Charset.forName("windows-1252");
    private static final int LINEAS = 44;

    public byte[] crear(String titulo, List<String> filas) throws IOException {
        PDType1Font fuente = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        var lineas = new ArrayList<String>();
        for (String fila : filas) {
            ajustar(fila, fuente, lineas);
        }
        try (var documento = new PDDocument(); var bytes = new ByteArrayOutputStream()) {
            documento.getDocumentInformation().setTitle(titulo);
            int paginas = Math.max(1,(lineas.size() + LINEAS - 1) / LINEAS);
            for (int i = 0; i < paginas; i++) {
                PDPage pagina = new PDPage(PDRectangle.A4);
                documento.addPage(pagina);
                try (var texto = new PDPageContentStream(documento,pagina)) {
                    texto.beginText();
                    texto.setFont(fuente,18);
                    texto.newLineAtOffset(42,790);
                    texto.showText(titulo);
                    texto.newLineAtOffset(0,-25);
                    texto.setFont(fuente,11);
                    texto.showText("Colegio Toribio Rodríguez de Mendoza | " + (i + 1) + " / " + paginas);
                    texto.setLeading(15);
                    texto.newLineAtOffset(0,-24);
                    for (String linea : lineas.subList(i * LINEAS, Math.min(lineas.size(),(i + 1) * LINEAS))) {
                        texto.showText(linea);
                        texto.newLine();
                    }
                    texto.endText();
                }
            }
            documento.save(bytes);
            return bytes.toByteArray();
        }
    }

    private void ajustar(String texto, PDType1Font fuente, List<String> lineas) throws IOException {
        String limpio = new String(texto.replaceAll("\\p{Cntrl}", " ").getBytes(LATINO), LATINO)
                .replace('­','-').replace(' ',' ');
        if (limpio.isBlank()) {
            lineas.add("");
            return;
        }
        int inicio = 0;
        float ancho = 0;
        for (int i = 0; i < limpio.length(); i++) {
            float siguiente = fuente.getStringWidth(String.valueOf(limpio.charAt(i))) * 0.011f;
            if (ancho + siguiente > 500) {
                lineas.add(limpio.substring(inicio,i));
                inicio = i;
                ancho = 0;
            }
            ancho += siguiente;
        }
        lineas.add(limpio.substring(inicio));
    }
}
