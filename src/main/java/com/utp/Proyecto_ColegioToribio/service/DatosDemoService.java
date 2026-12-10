package com.utp.Proyecto_ColegioToribio.service;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.IntStream;

import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.utp.Proyecto_ColegioToribio.dto.ActividadForm;
import com.utp.Proyecto_ColegioToribio.dto.LibroForm;
import com.utp.Proyecto_ColegioToribio.repository.AsistenciaAcademicaRepository;
import com.utp.Proyecto_ColegioToribio.repository.BibliotecaRepository;

@Service
@Profile("demo & !prod & !migrar & !aprovisionar")
public class DatosDemoService {
    private static final String DOMINIO = "@colegio.local";
    private static final String CLAVE = "ColegioDemo2026!";
    private static final String ACTOR = "carga-demo";
    private static final String MARCA = "DEMO_INICIALIZADA";

    private final JdbcTemplate jdbc;
    private final AdministrarCuentasService cuentas;
    private final AsistenciaAcademicaService asistencia;
    private final AsistenciaAcademicaRepository auditoria;
    private final BibliotecaRepository catalogo;
    private final BibliotecaService biblioteca;
    private final AgendaService agenda;
    private final InformePdfService pdf;

    public DatosDemoService(JdbcTemplate jdbc, AdministrarCuentasService cuentas,
            AsistenciaAcademicaService asistencia, AsistenciaAcademicaRepository auditoria,
            BibliotecaRepository catalogo, BibliotecaService biblioteca, AgendaService agenda, InformePdfService pdf) {
        this.jdbc = jdbc;
        this.cuentas = cuentas;
        this.asistencia = asistencia;
        this.auditoria = auditoria;
        this.catalogo = catalogo;
        this.biblioteca = biblioteca;
        this.agenda = agenda;
        this.pdf = pdf;
    }

    @Transactional(rollbackFor = IOException.class)
    public void preparar() throws IOException {
        if (!"colegio_demo".equalsIgnoreCase(jdbc.queryForObject("SELECT DATABASE()", String.class))) {
            throw new IllegalStateException("El perfil demo solo puede cargar datos en la base colegio_demo.");
        }
        catalogo.bloquearEscritura();
        if (existe("SELECT COUNT(*) FROM auditoria_escolar WHERE actor = 'carga-demo' AND accion = 'DEMO_INICIALIZADA'")) {
            return;
        }
        if (existe("""
                SELECT (SELECT COUNT(*) FROM usuario) + (SELECT COUNT(*) FROM alumno)
                    + (SELECT COUNT(*) FROM docente) + (SELECT COUNT(*) FROM aula)
                    + (SELECT COUNT(*) FROM curso) + (SELECT COUNT(*) FROM ficha_alumno)
                    + (SELECT COUNT(*) FROM actividad_escolar) + (SELECT COUNT(*) FROM libro_digital)
                    + (SELECT COUNT(*) FROM registro_asistencia)
                """)) {
            throw new IllegalStateException("La primera carga requiere un esquema de demostración sin datos escolares.");
        }

        LocalDate hoy = asistencia.hoy();
        cargarColegio(hoy);
        cargarBiblioteca(hoy.getYear());
        cargarAgenda(hoy);
        auditoria.auditar(ACTOR, MARCA, 0);
        LoggerFactory.getLogger(getClass()).info("Datos de demostración cargados. Acceso disponible en /login.");
    }

    private void cargarColegio(LocalDate hoy) {
        crearCuenta("admin", "Administración de prueba", "ADMIN");
        crearCuenta("director", "Dirección de prueba", "DIRECTOR");
        crearCuenta("biblioteca", "Biblioteca de prueba", "BIBLIOTECA");
        crearCuenta("docente", "Lucía Salazar", "DOCENTE");
        crearCuenta("estudiante", "Valeria Ríos", "ALUMNO");
        crearCuenta("estudiante2", "Mateo Vega", "ALUMNO");

        jdbc.update("""
                INSERT INTO aula (nivel,grado,seccion,año_academico)
                VALUES ('Secundaria',2,'A',?),('Secundaria',2,'B',?)
                """, hoy.getYear(), hoy.getYear());
        jdbc.update("INSERT INTO curso (nombre_curso) VALUES ('Comunicación'),('Ciencia y Tecnología')");
        int aulaA = jdbc.queryForObject("SELECT id FROM aula WHERE seccion='A'", Integer.class);
        int aulaB = jdbc.queryForObject("SELECT id FROM aula WHERE seccion='B'", Integer.class);
        jdbc.update("""
                INSERT INTO docente (nombres,apellidos,dni,especialidad,correo_electronico)
                VALUES ('Lucía','Salazar','99000001','Comunicación y tutoría',?)
                """, "docente" + DOMINIO);
        cuentas.vincular(usuario("docente"), "docente" + DOMINIO, ACTOR);
        jdbc.update("""
                INSERT INTO asignacion (docente_id,curso_id,aula_id)
                SELECT d.id,c.id,CASE WHEN c.nombre_curso='Comunicación' THEN ? ELSE ? END
                FROM docente d CROSS JOIN curso c WHERE d.usuario_id=?
                """, aulaA, aulaB, usuario("docente"));

        alumno(aulaA, "AL-DEMO-01", "Valeria", "Ríos", "99000002", "estudiante");
        alumno(aulaA, "AL-DEMO-02", "Mateo", "Vega", "99000003", "estudiante2");
        alumno(aulaA, "AL-DEMO-03", "Sofía", "Quispe", "99000004", null);
        alumno(aulaB, "AL-DEMO-04", "Diego", "Flores", "99000005", null);
        alumno(aulaB, "AL-DEMO-05", "Camila", "Torres", "99000006", null);
        alumno(aulaB, "AL-DEMO-06", "Bruno", "Mendoza", "99000007", null);

        String correo = "docente" + DOMINIO;
        var asignaciones = asistencia.asignaciones(correo);
        var estados = List.of("presente", "presente", "tarde", "ausente", "justificado");
        int dias = Math.min(5, hoy.getDayOfYear());
        for (int i = 0; i < dias; i++) {
            LocalDate fecha = hoy.minusDays(i);
            for (var asignacion : asignaciones) {
                var filas = asistencia.plan(correo, asignacion.id(), fecha).filas();
                int desplazamiento = i + (asignacion.aula() == aulaA ? 0 : 2);
                List<String> marcas = IntStream.range(0, filas.size())
                        .mapToObj(posicion -> estados.get((posicion + desplazamiento) % estados.size())).toList();
                asistencia.guardar(correo, asignacion.id(), fecha, false,
                        filas.stream().map(AsistenciaAcademicaRepository.Fila::alumno).toList(),
                        marcas, marcas.stream().map(DatosDemoService::observacion).toList());
            }
        }
    }

    private void crearCuenta(String cuenta, String nombre, String rol) {
        cuentas.aprovisionar(cuenta + DOMINIO, nombre, rol, CLAVE, ACTOR);
    }

    private int usuario(String cuenta) {
        return jdbc.queryForObject("SELECT id FROM usuario WHERE correo_electronico=?", Integer.class, cuenta + DOMINIO);
    }

    private void alumno(int aula, String codigo, String nombres, String apellidos, String dni, String cuenta) {
        jdbc.update("""
                INSERT INTO alumno (aula_id,codigo_alumno,nombres,apellidos) VALUES (?,?,?,?)
                """, aula, codigo, nombres, apellidos);
        jdbc.update("""
                INSERT INTO ficha_alumno (alumno_id,dni,fecha_nacimiento,direccion,nombre_apoderado,telefono_apoderado)
                SELECT id,?,?,?,?,? FROM alumno WHERE codigo_alumno=?
                """, dni, LocalDate.of(asistencia.hoy().getYear() - 13, 6, 15), "Av. de la Demostración 100",
                "Apoderado de muestra", "000000000", codigo);
        if (cuenta != null) {
            cuentas.vincular(usuario(cuenta), codigo, ACTOR);
        }
    }

    private static String observacion(String estado) {
        return switch (estado) {
            case "tarde" -> "Ingreso después del timbre (dato ficticio).";
            case "ausente" -> "Ausencia registrada para la demostración.";
            case "justificado" -> "Permiso escolar ficticio.";
            default -> "";
        };
    }

    private void cargarBiblioteca(int anio) throws IOException {
        jdbc.update("INSERT INTO categoria (nombre_categoria) VALUES ('Ciencias'),('Lectura'),('Ciudadanía')");
        cargarLibro("El huerto de la escuela", "Ciencias", anio, List.of(
                "La clase sembró rábanos en dos macetas iguales. Una recibió luz directa y la otra quedó a la sombra.",
                "Cada equipo anotó la humedad y la altura de las plantas al iniciar la jornada.",
                "Pregunta: ¿cómo cambiarías el experimento para estudiar solo cuánta agua necesita una planta?"));
        cargarLibro("El cuaderno de la estación", "Lectura", anio, List.of(
                "Valeria encontró un cuaderno vacío en el banco de la estación. En la primera página escribió la hora.",
                "Al volver al día siguiente, alguien había dibujado un mapa que comenzaba en el mismo banco.",
                "Actividad: escribe un final donde el mapa lleve a un lugar conocido, visto de otra manera."));
        cargarLibro("Acuerdos para nuestra aula", "Ciudadanía", anio, List.of(
                "La clase acordó dejar espacio para que todas las personas pudieran participar.",
                "Cada viernes reservaron diez minutos para revisar un acuerdo y proponer una mejora.",
                "Actividad: propón un acuerdo, indica cómo se puede observar y elige una fecha para revisarlo."));
        List<Integer> libros = jdbc.queryForList("SELECT id FROM libro_digital ORDER BY id", Integer.class);
        for (int i = 0; i < libros.size(); i++) {
            for (int lectura = 0; lectura <= i; lectura++) {
                catalogo.registrarLectura(libros.get(i), (lectura % 2 == 0 ? "estudiante" : "estudiante2") + DOMINIO);
            }
        }
    }

    private void cargarLibro(String titulo, String categoria, int anio, List<String> contenido) throws IOException {
        int idCategoria = jdbc.queryForObject("SELECT id FROM categoria WHERE nombre_categoria=?", Integer.class, categoria);
        var datos = new LibroForm(titulo, "Equipo de demostración", "Material ficticio escolar", anio, idCategoria);
        biblioteca.guardar(null, datos, new PdfDeMuestra(pdf.crear(titulo, contenido)), ACTOR);
    }

    private void cargarAgenda(LocalDate hoy) {
        actividad("Feria del huerto escolar", hoy.plusDays(3), 9);
        actividad("Club de lectura de secundaria", hoy.plusDays(6), 10);
        actividad("Reunión informativa para familias", hoy.plusDays(10), 16);
    }

    private void actividad(String titulo, LocalDate dia, int hora) {
        var inicio = LocalDateTime.of(dia, LocalTime.of(hora, 0));
        agenda.crear(new ActividadForm(titulo, inicio, inicio.plusHours(1)));
    }

    private boolean existe(String consulta) {
        Long cantidad = jdbc.queryForObject(consulta, Long.class);
        return cantidad != null && cantidad > 0;
    }

    private record PdfDeMuestra(byte[] bytes) implements MultipartFile {
        @Override public String getName() { return "pdf"; }
        @Override public String getOriginalFilename() { return "lectura-de-muestra.pdf"; }
        @Override public String getContentType() { return "application/pdf"; }
        @Override public boolean isEmpty() { return bytes.length == 0; }
        @Override public long getSize() { return bytes.length; }
        @Override public byte[] getBytes() { return bytes; }
        @Override public InputStream getInputStream() { return new ByteArrayInputStream(bytes); }
        @Override public void transferTo(File destino) throws IOException { Files.write(destino.toPath(), bytes); }
    }
}
