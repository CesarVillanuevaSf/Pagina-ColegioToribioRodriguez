package com.utp.Proyecto_ColegioToribio;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.apache.pdfbox.Loader;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.utp.Proyecto_ColegioToribio.service.AgendaService;
import com.utp.Proyecto_ColegioToribio.service.InformePdfService;

@AutoConfigureMockMvc
@SpringBootTest(properties = {"colegio.agenda.scheduler.enabled=false","spring.jpa.hibernate.ddl-auto=none"})
@Transactional
class ApplicationTests {
    private static final LocalDate HOY = LocalDate.now(ZoneId.of("America/Lima"));
    private static final String CLAVE = "Clave-de-prueba-2026";
    private static final String DOCENTE = "docente@example.test";
    private static final String ALUMNO = "a1@example.test";
    private static final String DIRECTOR = "director@example.test";
    private static final String BIBLIOTECA = "biblioteca@example.test";
    private static final String ADMIN = "admin@example.test";
    private static final Path ARCHIVOS = archivosTemporal();

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PasswordEncoder encoder;
    @Autowired private AgendaService agenda;
    @Autowired private InformePdfService pdf;

    private static Path archivosTemporal() {
        try {
            return Files.createTempDirectory(Path.of(System.getProperty("user.dir"), "target"), "libros-it-");
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    @DynamicPropertySource
    static void configuracion(DynamicPropertyRegistry props) {
        String mysql = java.util.Optional.ofNullable(System.getenv("COLEGIO_TEST_MYSQL_URL"))
                .filter(url -> !url.isBlank()).orElse(null);
        if (mysql != null && !mysql.matches("jdbc:mysql://127[.]0[.]0[.]1:33971/colegio_qa(?:[?].*)?")) {
            throw new IllegalArgumentException("La suite MySQL requiere la base de QA aislada.");
        }
        props.add("spring.datasource.url", () -> mysql == null ? "jdbc:h2:mem:colegio-test;MODE=MySQL;DB_CLOSE_DELAY=-1" : mysql);
        props.add("spring.datasource.username", () -> mysql == null ? "sa" : System.getenv("COLEGIO_TEST_MYSQL_USER"));
        props.add("spring.datasource.password", () -> mysql == null ? "" : System.getenv("COLEGIO_TEST_MYSQL_PASSWORD"));
        props.add("spring.sql.init.mode", () -> mysql == null ? "always" : "never");
        props.add("spring.sql.init.schema-locations", () -> "classpath:schema-h2.sql");
        props.add("colegio.biblioteca.directorio", ARCHIVOS::toString);
    }

    @AfterAll
    static void limpiarArchivos() throws java.io.IOException {
        try (var lista = Files.list(ARCHIVOS)) {
            for (Path archivo : lista.toList()) Files.deleteIfExists(archivo);
        }
        Files.deleteIfExists(ARCHIVOS);
    }

    @BeforeEach
    void sembrar() {
        String hash = encoder.encode(CLAVE);
        cuenta(110,ADMIN,"ADMIN",hash);
        cuenta(111,DOCENTE,"DOCENTE",hash);
        cuenta(112,ALUMNO,"ALUMNO",hash);
        cuenta(113,"a2@example.test","ALUMNO",hash);
        cuenta(114,DIRECTOR,"DIRECTOR",hash);
        cuenta(115,BIBLIOTECA,"BIBLIOTECA",hash);
        cuenta(116,"otro@example.test","DOCENTE",hash);
        jdbc.update("""
                INSERT INTO aula(id,nivel,grado,seccion,año_academico)
                VALUES (11,'Primaria',2,'A',?),(12,'Primaria',3,'B',?)
                """,HOY.getYear(),HOY.getYear());
        jdbc.update("INSERT INTO curso(id,nombre_curso) VALUES (21,'Matemática')");
        jdbc.update("""
                INSERT INTO docente(id,usuario_id,nombres,apellidos,dni,especialidad,correo_electronico)
                VALUES(31,111,'Ana','Docente','00000031','Matemática',?),
                      (32,116,'Luis','Otro','00000032','Matemática','otro@example.test')
                """,DOCENTE);
        jdbc.update("INSERT INTO asignacion(id,docente_id,curso_id,aula_id) VALUES (41,31,21,11),(42,32,21,12)");
        jdbc.update("""
                INSERT INTO alumno(id,usuario_id,aula_id,codigo_alumno,nombres,apellidos)
                VALUES (51,112,11,'AL-01','Ada','Quispe'),(52,113,11,'AL-02','Bruno','Rojas'),
                    (53,NULL,12,'AL-03','Carla','Suárez')
                """);
        jdbc.update("""
                INSERT INTO ficha_alumno(alumno_id,dni,fecha_nacimiento,direccion,nombre_apoderado,telefono_apoderado)
                VALUES (51,'00000051','2017-05-09','Calle de prueba','Apoderado de prueba','555555')
                """);
        jdbc.update("INSERT INTO categoria(id,nombre_categoria) VALUES(91,'Historia de prueba')");
    }

    private void cuenta(int id,String correo,String rol,String hash) {
        jdbc.update("""
                INSERT INTO usuario(id,nombre_usuario,correo_electronico,contraseña,estado,rol_id)
                SELECT ?,?,?,?,1,id FROM Roles WHERE nombre=?
                """,id,correo,correo,hash,rol);
    }

    @Test
    void publicaPortadaYRecursosYRestringePanel() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(content().string(containsString("de Mendoza")));
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(content().string(containsString("_csrf")));
        mvc.perform(get("/panel")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/img/escudo-colegio.webp")).andExpect(status().isOk());
        mvc.perform(get("/css/tailwind.css")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void dejaInformacionInstitucionalPublicaYRequiereSesionParaServicios() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Vacantes y matrícula")))
                .andExpect(content().string(not(containsString("href=\"/servicios\""))));
        mvc.perform(get("/nosotros")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Nuestro compromiso")));
        mvc.perform(get("/contacto")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Correo institucional")));
        mvc.perform(get("/servicios")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/servicios").with(user(ALUMNO).roles("ALUMNO"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Biblioteca digital")));
    }

    @Test
    void publicaNoticiasConFotosYDejaLosAvisosDisponiblesParaInvitados() throws Exception {
        var pixels = new java.awt.image.BufferedImage(12, 12, java.awt.image.BufferedImage.TYPE_INT_RGB);
        var bytes = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(pixels, "png", bytes);
        var foto = new MockMultipartFile("fotos", "actividad.png", "image/png", bytes.toByteArray());

        mvc.perform(get("/admin/noticias").with(user(DOCENTE).roles("DOCENTE")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/admin/noticias").with(user(ADMIN).roles("ADMIN")))
                .andExpect(status().isOk());
        mvc.perform(multipart("/admin/noticias").file(foto).with(user(ADMIN).roles("ADMIN")).with(csrf())
                .param("titulo", "Día del Logro").param("tipo", "NOTICIA").param("contenido", "Exposición de proyectos."))
                .andExpect(status().is3xxRedirection());
        int noticia = jdbc.queryForObject("SELECT id FROM publicacion_escolar WHERE titulo = 'Día del Logro'", Integer.class);
        int imagen = jdbc.queryForObject("SELECT id FROM imagen_publicacion WHERE publicacion_id = ?", Integer.class, noticia);

        mvc.perform(get("/noticias")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Día del Logro")));
        mvc.perform(get("/noticias/" + noticia)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Exposición de proyectos.")));
        mvc.perform(get("/noticias/imagen/" + imagen)).andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"));

        mvc.perform(post("/admin/noticias").with(user(ADMIN).roles("ADMIN")).with(csrf())
                .param("titulo", "Información de matrícula").param("tipo", "VACANTES")
                .param("contenido", "Consulta con secretaría."))
                .andExpect(status().is3xxRedirection());
        mvc.perform(multipart("/admin/carrusel").file(foto).file(foto).with(user(ADMIN).roles("ADMIN")).with(csrf())
                .param("titulo", "Imágenes para la portada").param("tipo", "AVISO").param("contenido", "Actividad escolar."))
                .andExpect(redirectedUrl("/admin/dashboard#carrusel-admin"));
        int anuncio = jdbc.queryForObject("SELECT id FROM publicacion_escolar WHERE tipo = 'AVISO'", Integer.class);
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM imagen_publicacion WHERE publicacion_id = ?",
                Integer.class, anuncio));
        String portada = mvc.perform(get("/invitados")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Imágenes para la portada")))
                .andExpect(content().string(containsString("Información de matrícula")))
                .andExpect(content().string(not(containsString("data-carrusel-anterior"))))
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        org.junit.jupiter.api.Assertions.assertTrue(
                portada.indexOf("Noticias escolares</h2>") < portada.indexOf("Vacantes y matrícula</h2>"));
        mvc.perform(get("/vacantes")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Información de matrícula")));
    }

    @Test
    void soloElAdministradorPuedeEditarYEliminarUnAnuncio() throws Exception {
        jdbc.update("""
                INSERT INTO publicacion_escolar(id, titulo, contenido, tipo)
                VALUES (401, 'Anuncio original', 'Texto original', 'AVISO')
                """);
        jdbc.update("INSERT INTO imagen_publicacion(id, publicacion_id, datos) VALUES (402, 401, ?)",
                new byte[] { 1, 2, 3 });

        String editar = "/admin/noticias/401/editar";
        String eliminar = "/admin/noticias/401/eliminar";
        mvc.perform(get(editar).with(user(ADMIN).roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Anuncio original")));
        mvc.perform(post(editar).with(user(DOCENTE).roles("DOCENTE")).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post(editar).with(user(ADMIN).roles("ADMIN")).with(csrf())
                .param("titulo", "Anuncio actualizado").param("contenido", "Texto nuevo").param("tipo", "AVISO"))
                .andExpect(redirectedUrl("/admin/noticias#recientes"));
        mvc.perform(get("/invitados")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Anuncio actualizado")));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM imagen_publicacion WHERE id = 402", Integer.class));

        mvc.perform(get(eliminar).with(user(ADMIN).roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Eliminar publicación")));
        mvc.perform(get("/noticias/401")).andExpect(status().isOk());
        mvc.perform(post(eliminar).with(user(ADMIN).roles("ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(post(eliminar).with(user(DOCENTE).roles("DOCENTE")).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post(eliminar).with(user(ADMIN).roles("ADMIN")).with(csrf()))
                .andExpect(redirectedUrl("/admin/noticias#recientes"));
        mvc.perform(get("/noticias/401")).andExpect(status().isNotFound());
        mvc.perform(get("/noticias/imagen/402")).andExpect(status().isNotFound());
    }

    @Test
    void autenticaConCodigoYCorreoComparteLimiteYRecuperaAlVencer() throws Exception {
        mvc.perform(post("/login").with(csrf()).param("username","AL-01").param("password",CLAVE))
                .andExpect(redirectedUrl("/panel"));
        mvc.perform(post("/login").with(csrf()).param("username",ALUMNO).param("password","incorrecta"))
                .andExpect(redirectedUrl("/login?error"));
        mvc.perform(post("/login").with(csrf()).param("username","al-01").param("password","incorrecta"))
                .andExpect(redirectedUrl("/login?error"));
        mvc.perform(post("/login").with(csrf()).param("username",ALUMNO).param("password","incorrecta"))
                .andExpect(redirectedUrl("/login?bloqueado"));
        mvc.perform(post("/login").with(csrf()).param("username",ALUMNO).param("password",CLAVE))
                .andExpect(redirectedUrl("/login?bloqueado"));
        assertEquals(3,jdbc.queryForObject("SELECT fallos FROM acceso_intentos WHERE usuario_id=112",Integer.class));
        jdbc.update("UPDATE acceso_intentos SET vence=? WHERE usuario_id=112",LocalDateTime.of(2000,1,1,0,0));
        mvc.perform(post("/login").with(csrf()).param("username",ALUMNO).param("password",CLAVE))
                .andExpect(redirectedUrl("/panel"));
        jdbc.update("UPDATE usuario SET estado=0 WHERE id=112");
        mvc.perform(post("/login").with(csrf()).param("username",ALUMNO).param("password",CLAVE))
                .andExpect(redirectedUrl("/login?inactiva"));
    }

    @Test
    void conservaPermisosYRevocaSesionesCuandoCambiaLaCuenta() throws Exception {
        mvc.perform(get("/admin/dashboard").with(user(DIRECTOR).roles("DIRECTOR"))).andExpect(status().isOk());
        mvc.perform(get("/admin/usuarios").with(user(DIRECTOR).roles("DIRECTOR"))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/usuarios").with(user(ADMIN).roles("ADMIN"))).andExpect(status().isOk());
        mvc.perform(get("/admin/docentes").with(user(ADMIN).roles("ADMIN"))).andExpect(status().isOk());
        mvc.perform(get("/asistencia").with(user(DIRECTOR).roles("DIRECTOR"))).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Registrar o corregir asistencia"))));
        mvc.perform(get("/asistencia/registrar").with(user(ADMIN).roles("ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(get("/reportes/asistencia").with(user(BIBLIOTECA).roles("BIBLIOTECA"))).andExpect(status().isForbidden());
        var sesion = (MockHttpSession) mvc.perform(post("/login").with(csrf()).param("username",DOCENTE).param("password",CLAVE))
                .andExpect(redirectedUrl("/panel")).andReturn().getRequest().getSession(false);
        mvc.perform(get("/panel").session(sesion)).andExpect(status().isOk());
        mvc.perform(post("/admin/usuarios/111").with(user(ADMIN).roles("ADMIN")).with(csrf()).param("rol","DOCENTE"))
                .andExpect(redirectedUrl("/admin/usuarios"));
        mvc.perform(get("/panel").session(sesion)).andExpect(redirectedUrl("/login?sesion"));
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM auditoria_escolar WHERE accion='CUENTA_ACTUALIZADA'",Integer.class));
    }

    @Test
    void creaVinculaYCambiaLaClaveDeUnaCuentaEscolar() throws Exception {
        String correo = "alumna-nueva@example.test";
        String nueva = "Nueva-clave-segura-2026";
        mvc.perform(post("/admin/usuarios/nuevo").with(user(ADMIN).roles("ADMIN")).with(csrf())
                .param("nombre","Alumna nueva").param("correo",correo).param("rol","ALUMNO").param("clave",CLAVE))
                .andExpect(redirectedUrl("/admin/usuarios"));
        int id = jdbc.queryForObject("SELECT id FROM usuario WHERE correo_electronico=?",Integer.class,correo);
        mvc.perform(post("/admin/usuarios/" + id + "/vincular").with(user(ADMIN).roles("ADMIN")).with(csrf())
                .param("identificador","AL-03")).andExpect(redirectedUrl("/admin/usuarios"));
        assertEquals(id,jdbc.queryForObject("SELECT usuario_id FROM alumno WHERE id=53",Integer.class));
        mvc.perform(post("/perfil/clave").with(user(correo).roles("ALUMNO")).with(csrf())
                .param("actual",CLAVE).param("nueva",nueva).param("confirmar",nueva))
                .andExpect(redirectedUrl("/login?clave"));
        mvc.perform(post("/login").with(csrf()).param("username","AL-03").param("password",nueva))
                .andExpect(redirectedUrl("/panel"));
    }

    @Test
    void conservaElRolDocenteHistoricoYPermiteAdministrarSuFicha() throws Exception {
        jdbc.update("UPDATE Roles SET nombre = 'Docente' WHERE nombre = 'DOCENTE'");
        String cuentas = mvc.perform(get("/admin/usuarios").with(user(ADMIN).roles("ADMIN")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String fichaCuenta = cuentas.split("action=\"/admin/usuarios/111\"", 2)[1].split("</form>", 2)[0];
        org.junit.jupiter.api.Assertions.assertTrue(
                fichaCuenta.contains("value=\"DOCENTE\" selected=\"selected\""));
        mvc.perform(post("/admin/usuarios/111").with(user(ADMIN).roles("ADMIN")).with(csrf())
                .param("rol", "DOCENTE").param("activa", "true"))
                .andExpect(redirectedUrl("/admin/usuarios"));
        assertEquals("Docente", jdbc.queryForObject("""
                SELECT r.nombre FROM usuario u JOIN Roles r ON r.id = u.rol_id WHERE u.id = 111
                """, String.class));

        mvc.perform(get("/admin/docentes/31/editar").with(user(ADMIN).roles("ADMIN")))
                .andExpect(status().isOk());
        mvc.perform(post("/admin/docentes/31/editar").with(user(DOCENTE).roles("DOCENTE")).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/docentes/31/editar").with(user(ADMIN).roles("ADMIN")).with(csrf())
                .param("nombres", "Ana").param("apellidos", "Docente").param("dni", "00000031")
                .param("especialidad", "Inglés").param("correo", DOCENTE))
                .andExpect(redirectedUrl("/admin/docentes"));
        assertEquals("Inglés", jdbc.queryForObject("SELECT especialidad FROM docente WHERE id = 31", String.class));
        assertEquals(111, jdbc.queryForObject("SELECT usuario_id FROM docente WHERE id = 31", Integer.class));

        mvc.perform(post("/admin/docentes/nuevo").with(user(ADMIN).roles("ADMIN")).with(csrf())
                .param("nombres", "Nueva").param("apellidos", "Docente").param("dni", "00000062")
                .param("especialidad", "Ciencias").param("correo", "nueva@example.test"))
                .andExpect(redirectedUrl("/admin/docentes"));
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM docente WHERE correo_electronico = 'nueva@example.test'", Integer.class));
    }

    @Test
    void asignaCursosAlAulaYElAlumnoSoloVeSuMatricula() throws Exception {
        var admin = user(ADMIN).roles("ADMIN");
        var alumno = user(ALUMNO).roles("ALUMNO");
        String anio = Integer.toString(HOY.getYear() + 1);

        mvc.perform(get("/admin/cursos").with(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Docente encargado")));
        mvc.perform(get("/admin/matriculas").with(admin)).andExpect(status().isOk());
        mvc.perform(get("/admin/matriculas/51/editar").with(admin)).andExpect(status().isOk());
        mvc.perform(post("/admin/matriculas/51/editar").with(alumno).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/cursos").with(admin).with(csrf())
                .param("curso", "Curso de séptimo").param("docente", "31")
                .param("aula.nivel", "Primaria").param("aula.grado", "7")
                .param("aula.seccion", "C").param("aula.anio", anio))
                .andExpect(redirectedUrl("/admin/cursos"));
        mvc.perform(post("/admin/cursos").with(admin).with(csrf())
                .param("curso", "Curso de otra sección").param("docente", "32")
                .param("aula.nivel", "Primaria").param("aula.grado", "7")
                .param("aula.seccion", "B").param("aula.anio", anio))
                .andExpect(redirectedUrl("/admin/cursos"));
        mvc.perform(post("/admin/matriculas/51/editar").with(admin).with(csrf())
                .param("codigo", "AL-01").param("nombres", "Ada").param("apellidos", "Quispe")
                .param("aula.nivel", "Primaria").param("aula.grado", "7")
                .param("aula.seccion", "C").param("aula.anio", anio))
                .andExpect(redirectedUrl("/admin/matriculas"));
        mvc.perform(get("/perfil").with(alumno).param("seccion", "B"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Primaria 7 C")))
                .andExpect(content().string(containsString("Curso de séptimo")))
                .andExpect(content().string(containsString("Ana Docente")))
                .andExpect(content().string(not(containsString("Curso de otra sección"))));
        mvc.perform(post("/admin/matriculas").with(admin).with(csrf())
                .param("codigo", "AL-NUEVO").param("nombres", "Alumna").param("apellidos", "Nueva")
                .param("aula.nivel", "Secundaria").param("aula.grado", "8")
                .param("aula.seccion", "A").param("aula.anio", anio))
                .andExpect(status().isOk()).andExpect(content().string(containsString("notice-error")));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM alumno WHERE codigo_alumno = 'AL-NUEVO'",
                Integer.class));
    }

    @Test
    void tableroCuentaUnaVezCadaAlumnoPorSeccionYFecha() throws Exception {
        jdbc.update("INSERT INTO curso(id, nombre_curso) VALUES (22, 'Comunicación')");
        jdbc.update("INSERT INTO asignacion(id, docente_id, curso_id, aula_id) VALUES (43, 31, 22, 11)");
        jdbc.update("""
                INSERT INTO registro_asistencia(id, asignacion_id, fecha, hora_registro, individual)
                VALUES (61, 41, ?, '08:00:00', TRUE), (62, 43, ?, '09:00:00', TRUE),
                       (63, 42, ?, '08:00:00', TRUE)
                """, HOY, HOY, HOY.minusDays(1));
        jdbc.update("""
                INSERT INTO detalle_asistencia(registro_id, alumno_id, estado_asistencia, observaciones)
                VALUES (61, 51, 'presente', ''), (62, 51, 'tarde', ''),
                       (61, 52, 'ausente', ''), (63, 53, 'presente', '')
                """);

        mvc.perform(get("/admin/dashboard").with(user(ADMIN).roles("ADMIN")).param("fecha", HOY.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Administración escolar")))
                .andExpect(content().string(containsString("Matriculados: 2")))
                .andExpect(content().string(containsString("Asistieron: 1")))
                .andExpect(content().string(containsString("Sin asistencia registrada para esta fecha.")))
                .andExpect(content().string(not(containsString("Asistieron: 2"))));
    }

    @Test
    void registraCorrigeYProtegeElHistorialIndividual() throws Exception {
        var docente = user(DOCENTE).roles("DOCENTE");
        mvc.perform(get("/asistencia/registrar").with(docente).param("asignacion","41").param("fecha",HOY.toString()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Quispe")));
        mvc.perform(get("/asistencia/registrar").with(docente).param("asignacion","42"))
                .andExpect(status().isNotFound());
        mvc.perform(jornada(false).param("alumno","51","53").param("estado","presente","ausente")
                .param("observacion","","")).andExpect(status().isOk());
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM registro_asistencia WHERE asignacion_id=41",Integer.class));
        mvc.perform(jornada(false).param("alumno","51","52").param("estado","presente","ausente")
                .param("observacion","Coma, literal","Ausencia")).andExpect(redirectedUrl("/asistencia"));
        mvc.perform(jornada(false).param("alumno","51","52").param("estado","presente","presente")
                .param("observacion","","")).andExpect(status().isOk());
        mvc.perform(jornada(true).param("alumno","51","52").param("estado","presente","justificado")
                .param("observacion","Coma, literal","Justificación")).andExpect(redirectedUrl("/asistencia"));
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM registro_asistencia WHERE asignacion_id=41",Integer.class));
        assertEquals("justificado",jdbc.queryForObject("SELECT estado_asistencia FROM detalle_asistencia WHERE alumno_id=52",String.class));
        mvc.perform(get("/asistencia").with(user(ALUMNO).roles("ALUMNO")).param("curso","21"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Coma, literal")))
                .andExpect(content().string(not(containsString("Justificación"))));
        mvc.perform(get("/asistencia").with(docente).param("desde",HOY.plusDays(1).toString()).param("hasta",HOY.toString()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("fecha de inicio")));
        mvc.perform(get("/reportes/asistencia").with(user(DIRECTOR).roles("DIRECTOR"))
                .param("desde",HOY.toString()).param("hasta",HOY.toString()).param("nivel","").param("seccion",""))
                .andExpect(status().isOk()).andExpect(content().string(containsString("50.0%")));
        byte[] resultado = mvc.perform(get("/reportes/asistencia").with(user(DIRECTOR).roles("DIRECTOR"))
                .param("desde",HOY.toString()).param("hasta",HOY.toString()).param("exportar","true"))
                .andExpect(status().isOk()).andExpect(content().contentType("application/pdf")).andReturn().getResponse().getContentAsByteArray();
        try (var doc = Loader.loadPDF(resultado)) { assertEquals(1,doc.getNumberOfPages()); }
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder jornada(boolean editar) {
        return post("/asistencia/registrar").with(user(DOCENTE).roles("DOCENTE")).with(csrf())
                .param("asignacion","41").param("fecha",HOY.toString()).param("editar",Boolean.toString(editar));
    }

    @Test
    void perfilesMuestranSoloLosDatosAcademicosDeLaCuenta() throws Exception {
        jdbc.update("INSERT INTO curso(id, nombre_curso) VALUES (22, 'Curso de otra sección')");
        jdbc.update("UPDATE asignacion SET curso_id = 22 WHERE id = 42");
        jdbc.update("""
                INSERT INTO libro_digital(id, titulo, autor, editorial, año_publicacion, ruta_archivo)
                VALUES (91, 'Lectura personal', 'Autora', 'Editorial', 2026, 'ejemplo.pdf')
                """);
        jdbc.update("INSERT INTO consulta_libro(usuario_id, libro_id) VALUES (112, 91)");

        mvc.perform(get("/perfil").with(user(ALUMNO).roles("ALUMNO")).param("correo", "a2@example.test"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ada Quispe")))
                .andExpect(content().string(containsString("AL-01")))
                .andExpect(content().string(containsString("Apoderado de prueba")))
                .andExpect(content().string(containsString("555555")))
                .andExpect(content().string(containsString("Matemática")))
                .andExpect(content().string(containsString("Lectura personal")))
                .andExpect(content().string(not(containsString("Curso de otra sección"))));

        mvc.perform(get("/perfil").with(user("a2@example.test").roles("ALUMNO")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Lectura personal"))))
                .andExpect(content().string(not(containsString("555555"))));

        mvc.perform(get("/perfil").with(user(DOCENTE).roles("DOCENTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ana Docente")))
                .andExpect(content().string(containsString("Primaria · 2 A")))
                .andExpect(content().string(not(containsString("Curso de otra sección"))))
                .andExpect(content().string(not(containsString("555555"))));
    }

    @Test
    void muestraFichaSoloEnElAulaDelDocente() throws Exception {
        mvc.perform(get("/alumnos").with(user(DOCENTE).roles("DOCENTE")).param("q","Quispe"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("AL-01")));
        mvc.perform(get("/alumnos/51").with(user(DOCENTE).roles("DOCENTE"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Apoderado de prueba")));
        mvc.perform(get("/alumnos/52").with(user(DOCENTE).roles("DOCENTE"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("No registrado")));
        mvc.perform(get("/alumnos/53").with(user(DOCENTE).roles("DOCENTE"))).andExpect(status().isNotFound());
        mvc.perform(get("/alumnos/51").with(user(ALUMNO).roles("ALUMNO"))).andExpect(status().isForbidden());
    }

    @Test
    void conservaJornadasHistoricasYBloqueaLaEdicionVencida() throws Exception {
        jdbc.update("""
                INSERT INTO registro_asistencia(id,asignacion_id,fecha,hora_registro,estado_asistencia)
                VALUES (201,41,?,'08:00','presente')
                """,HOY);
        mvc.perform(get("/asistencia/registrar").with(user(DOCENTE).roles("DOCENTE")).param("asignacion","41"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("registro histórico")));
        mvc.perform(jornada(false).param("alumno","51","52").param("estado","presente","presente")
                .param("observacion","","")).andExpect(status().isOk());
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM registro_asistencia WHERE asignacion_id=41",Integer.class));
        LocalDate antiguo = HOY.minusDays(4);
        jdbc.update("UPDATE aula SET año_academico=? WHERE id=11",antiguo.getYear());
        jdbc.update("""
                INSERT INTO registro_asistencia(id,asignacion_id,fecha,hora_registro,individual)
                VALUES (202,41,?,'08:00',TRUE)
                """,antiguo);
        jdbc.update("""
                INSERT INTO detalle_asistencia(registro_id,alumno_id,estado_asistencia,observaciones)
                VALUES (202,51,'ausente','Dato anterior')
                """);
        mvc.perform(get("/asistencia/registrar").with(user(DOCENTE).roles("DOCENTE"))
                .param("asignacion","41").param("fecha",antiguo.toString()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("plazo")));
    }

    @Test
    void cargaBuscaEditaLeeReportaYArchivaElPdf() throws Exception {
        var bibliotecario = user(BIBLIOTECA).roles("BIBLIOTECA");
        var alumno = user(ALUMNO).roles("ALUMNO");
        mvc.perform(get("/admin/biblioteca/nuevo").with(bibliotecario)).andExpect(status().isOk())
                .andExpect(content().string(containsString("multipart/form-data")));
        var invalido = new MockMultipartFile("pdf","invalido.pdf","application/pdf","archivo inválido".getBytes());
        mvc.perform(formLibro(invalido)).andExpect(status().isOk()).andExpect(content().string(containsString("PDF válido")));
        byte[] bytes = pdf.crear("Historia",java.util.List.of("Lectura de prueba"));
        var archivo = new MockMultipartFile("pdf","libro.pdf","application/pdf",bytes);
        mvc.perform(formLibro(archivo)).andExpect(redirectedUrl("/admin/biblioteca"));
        mvc.perform(formLibro(archivo)).andExpect(status().isOk()).andExpect(content().string(containsString("Ya existe un libro")));
        int id = jdbc.queryForObject("SELECT id FROM libro_digital WHERE titulo='Historia de prueba'",Integer.class);
        mvc.perform(get("/biblioteca").with(alumno).param("titulo","Historia").param("autor","Autora").param("categoria","91"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Historia de prueba")));
        mvc.perform(get("/biblioteca/" + id).with(alumno)).andExpect(status().isOk());
        mvc.perform(get("/biblioteca/" + id + "/visor").with(alumno)).andExpect(status().isOk());
        mvc.perform(post("/biblioteca/" + id + "/lectura").with(alumno)).andExpect(status().isForbidden());
        mvc.perform(post("/biblioteca/" + id + "/lectura").with(alumno).with(csrf()))
                .andExpect(status().isOk()).andExpect(content().contentType("application/pdf"));
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM consulta_libro WHERE libro_id=?",Integer.class,id));
        mvc.perform(multipart("/admin/biblioteca/" + id + "/editar").with(bibliotecario).with(csrf())
                .param("titulo","Historia revisada").param("autor","Autora").param("editorial","Editorial revisada")
                .param("anio","2026").param("categoria","91")).andExpect(redirectedUrl("/admin/biblioteca"));
        mvc.perform(get("/reportes/biblioteca").with(bibliotecario).param("desde",HOY.minusDays(1).toString())
                .param("hasta",HOY.plusDays(1).toString())).andExpect(status().isOk())
                .andExpect(content().string(containsString("Historia revisada")));
        mvc.perform(get("/reportes/biblioteca").with(bibliotecario).param("desde",HOY.minusDays(1).toString())
                .param("hasta",HOY.plusDays(1).toString()).param("exportar","true")).andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"));
        mvc.perform(get("/admin/biblioteca/" + id + "/archivar").with(bibliotecario)).andExpect(status().isOk());
        jdbc.update("UPDATE libro_digital SET archivo_gestionado=? WHERE id=?",
                "00000000-0000-0000-0000-000000000000.pdf",id);
        mvc.perform(post("/biblioteca/" + id + "/lectura").with(alumno).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(post("/admin/biblioteca/" + id + "/archivar").with(bibliotecario).with(csrf()))
                .andExpect(redirectedUrl("/admin/biblioteca"));
        mvc.perform(post("/biblioteca/" + id + "/lectura").with(alumno).with(csrf())).andExpect(status().isNotFound());
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM consulta_libro WHERE libro_id=?",Integer.class,id));
    }

    private org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder formLibro(MockMultipartFile archivo) {
        return multipart("/admin/biblioteca/nuevo").file(archivo).with(user(BIBLIOTECA).roles("BIBLIOTECA")).with(csrf())
                .param("titulo","Historia de prueba").param("autor","Autora").param("editorial","Editorial")
                .param("anio","2026").param("categoria","91");
    }

    @Test
    void conservaAgendaYPerfil() throws Exception {
        var ahora = LocalDateTime.now(ZoneId.of("America/Lima")).withNano(0);
        mvc.perform(get("/admin/agenda").with(user(DOCENTE).roles("DOCENTE"))).andExpect(status().isForbidden());
        mvc.perform(post("/admin/agenda").with(user(ADMIN).roles("ADMIN")).with(csrf())
                .param("titulo","Feria escolar").param("inicio",ahora.plusDays(1).toString())
                .param("fin",ahora.plusDays(1).plusHours(1).toString())).andExpect(redirectedUrl("/admin/agenda"));
        jdbc.update("INSERT INTO actividad_escolar(titulo,inicio,fin) VALUES (?,?,?)",
                "Actividad pasada",ahora.minusHours(2),ahora.minusHours(1));
        agenda.finalizarVencidas();
        assertEquals("FINALIZADA",jdbc.queryForObject("SELECT estado FROM actividad_escolar WHERE titulo='Actividad pasada'",String.class));
        mvc.perform(get("/agenda").with(user(DOCENTE).roles("DOCENTE"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Feria escolar")));
        mvc.perform(post("/perfil").with(user(DOCENTE).roles("DOCENTE")).with(csrf()).param("nombre","Nombre nuevo"))
                .andExpect(redirectedUrl("/perfil?guardado"));
    }
}
