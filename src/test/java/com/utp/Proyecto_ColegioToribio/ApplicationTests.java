package com.utp.Proyecto_ColegioToribio;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.containsString;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.jdbc.core.JdbcTemplate;

import com.utp.Proyecto_ColegioToribio.dto.LibroForm;
import com.utp.Proyecto_ColegioToribio.repository.IndicadoresEscolaresRepository.Indicadores;
import com.utp.Proyecto_ColegioToribio.service.PortalEscolarService;
import com.utp.Proyecto_ColegioToribio.service.AgendaService;
import com.utp.Proyecto_ColegioToribio.service.GestionEscolarService;
import com.utp.Proyecto_ColegioToribio.service.PortalEscolarService.Asistencia;
import com.utp.Proyecto_ColegioToribio.service.PortalEscolarService.Libro;

@AutoConfigureMockMvc
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:colegio-test",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "colegio.agenda.scheduler.enabled=false"
})
class ApplicationTests {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PortalEscolarService portal;

    @MockitoBean
    private GestionEscolarService gestion;

    @Test
    void protegeRutasSegunRolEscolar() throws Exception {
        when(portal.indicadores()).thenReturn(new Indicadores(0, 0, 0, 0));
        when(portal.asistencia("director@example.test", true)).thenReturn(List.of());
        when(gestion.libros()).thenReturn(List.of());

        mvc.perform(get("/admin/dashboard").with(user("director@example.test").roles("DIRECTOR")))
                .andExpect(status().isOk());
        mvc.perform(get("/admin/usuarios").with(user("director@example.test").roles("DIRECTOR")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/asistencia").with(user("director@example.test").roles("DIRECTOR")))
                .andExpect(status().isOk());
        mvc.perform(get("/asistencia/registrar").with(user("director@example.test").roles("DIRECTOR")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/admin/biblioteca").with(user("biblioteca@example.test").roles("BIBLIOTECA")))
                .andExpect(status().isOk());
        mvc.perform(get("/admin/usuarios").with(user("biblioteca@example.test").roles("BIBLIOTECA")))
                .andExpect(status().isForbidden());
    }

    @Test
    void sirveEscudoInstitucionalComoRecursoPublico() throws Exception {
        mvc.perform(get("/img/escudo-colegio.webp"))
                .andExpect(status().isOk());
    }

    @Test
    void muestraPortadaYLoginYProtegePanel() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(content().string(containsString("de Mendoza")));
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(content().string(containsString("_csrf")));
        mvc.perform(get("/panel")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/panel").with(user("cuenta@example.test").roles("DOCENTE")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("cuenta@example.test")));
    }

    @Test
    void muestraCatalogoParaUsuariosAutenticados() throws Exception {
        when(portal.libros()).thenReturn(List.of(new Libro("Historia del Perú", "Autora", "Editorial", "Historia")));
        mvc.perform(get("/biblioteca")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/biblioteca").with(user("lector@example.test")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Historia del Perú")));
    }

    @Test
    void restringeAsistenciaSegunElRol() throws Exception {
        when(portal.asistencia("docente@example.test", false)).thenReturn(List.of(
                new Asistencia(LocalDate.of(2026, 12, 8), "Matemática", 2, "A", "presente")));

        mvc.perform(get("/asistencia").with(user("lector@example.test").roles("USUARIO")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/asistencia").with(user("docente@example.test").roles("DOCENTE")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Matemática")));
    }

    @Test
    void restringeTableroAAdministradores() throws Exception {
        when(portal.indicadores()).thenReturn(new Indicadores(120, 8, 24, 76));

        mvc.perform(get("/admin/dashboard")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/admin/dashboard").with(user("docente@example.test").roles("DOCENTE")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/admin/dashboard").with(user("admin@example.test").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("120")));
    }

    @Test
    void agendaProtegeCambiosYFinalizaActividades(@Autowired JdbcTemplate jdbc, @Autowired AgendaService agenda)
            throws Exception {
        jdbc.execute("""
                CREATE TABLE actividad_escolar (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    titulo VARCHAR(120) NOT NULL,
                    inicio TIMESTAMP NOT NULL,
                    fin TIMESTAMP NOT NULL,
                    estado VARCHAR(12) DEFAULT 'PROGRAMADA' NOT NULL
                )
                """);
        LocalDateTime ahora = LocalDateTime.now(ZoneId.of("America/Lima")).withSecond(0).withNano(0);
        mvc.perform(get("/admin/agenda").with(user("docente").roles("DOCENTE")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/admin/agenda").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
        mvc.perform(post("/admin/agenda").with(user("admin").roles("ADMIN")).with(csrf())
                .param("titulo", "Feria escolar")
                .param("inicio", ahora.plusDays(1).toString())
                .param("fin", ahora.plusDays(1).plusHours(1).toString()))
                .andExpect(redirectedUrl("/admin/agenda"));
        mvc.perform(get("/agenda").with(user("docente").roles("DOCENTE")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Feria escolar")));

        jdbc.update("INSERT INTO actividad_escolar (titulo, inicio, fin) VALUES (?, ?, ?)",
                "Actividad pasada", ahora.minusHours(2), ahora.minusHours(1));
        agenda.finalizarVencidas();
        assertEquals("FINALIZADA", jdbc.queryForObject(
                "SELECT estado FROM actividad_escolar WHERE titulo = 'Actividad pasada'", String.class));
        assertEquals("PROGRAMADA", jdbc.queryForObject(
                "SELECT estado FROM actividad_escolar WHERE titulo = 'Feria escolar'", String.class));
    }

    @Test
    void distinguePaginasPublicasYFormulariosAdministrativos() throws Exception {
        mvc.perform(get("/nosotros")).andExpect(status().isOk());
        mvc.perform(get("/servicios")).andExpect(status().isOk());
        mvc.perform(get("/contacto")).andExpect(status().isOk());
        mvc.perform(get("/admin/docentes").with(user("docente").roles("DOCENTE")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/admin/docentes").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
        mvc.perform(get("/admin/biblioteca").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Agregar libro")));
        mvc.perform(post("/admin/biblioteca").with(user("admin").roles("ADMIN")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/biblioteca").with(user("admin").roles("ADMIN")).with(csrf())
                .param("titulo", "Historia del Perú").param("autor", "Autora de prueba")
                .param("editorial", "Editorial de prueba").param("publicacion", "2026")
                .param("referencia", "historia.pdf"))
                .andExpect(redirectedUrl("/admin/biblioteca"));
        verify(gestion).crearLibro(new LibroForm(
                "Historia del Perú", "Autora de prueba", "Editorial de prueba", 2026, "historia.pdf"));
    }
}
