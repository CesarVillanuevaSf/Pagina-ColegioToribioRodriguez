package com.utp.Proyecto_ColegioToribio.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.utp.Proyecto_ColegioToribio.repository.AsistenciaAcademicaRepository;
import com.utp.Proyecto_ColegioToribio.repository.AsistenciaAcademicaRepository.Asignacion;
import com.utp.Proyecto_ColegioToribio.repository.AsistenciaAcademicaRepository.Cambio;
import com.utp.Proyecto_ColegioToribio.repository.AsistenciaAcademicaRepository.Fila;

@Service
public class AsistenciaAcademicaService {
    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final Set<String> ESTADOS = Set.of("presente", "tarde", "ausente", "justificado");
    private final AsistenciaAcademicaRepository repo;
    private final int plazo;

    public AsistenciaAcademicaService(AsistenciaAcademicaRepository repo,
            @Value("${colegio.asistencia.dias-edicion:3}") int plazo) {
        this.repo = repo;
        this.plazo = plazo;
    }

    public LocalDate hoy() {
        return LocalDate.now(LIMA);
    }

    public List<Asignacion> asignaciones(String correo) {
        return repo.asignaciones(correo);
    }

    public Plan plan(String correo, int id, LocalDate fecha) {
        return plan(correo, id, fecha, false);
    }

    private Plan plan(String correo, int id, LocalDate fecha, boolean bloquear) {
        var asignacion = asignaciones(correo).stream().filter(a -> a.id() == id).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Asignación no disponible"));
        if (fecha.isAfter(hoy()) || fecha.getYear() != asignacion.anio()) {
            throw new IllegalArgumentException("Selecciona una fecha del año de la asignación que no sea futura.");
        }
        var jornada = repo.jornada(id, fecha, bloquear);
        if (jornada.isEmpty()) {
            return new Plan(asignacion, repo.alumnos(asignacion.aula()), false, true, null, null);
        }
        var existente = jornada.orElseThrow();
        if (!existente.individual()) {
            return new Plan(asignacion, List.of(), true, false, existente.id(),
                    "Hay un registro histórico para esa fecha sin formato de asistencia individual.");
        }
        boolean vigente = !fecha.plusDays(plazo).isBefore(hoy());
        return new Plan(asignacion, repo.detalle(existente.id()), true, vigente, existente.id(),
                vigente ? null : "El plazo para corregir este registro terminó.");
    }

    @Transactional
    public void guardar(String correo, int id, LocalDate fecha, boolean editar,
            List<Integer> ids, List<String> estados, List<String> observaciones) {
        if (asignaciones(correo).stream().noneMatch(a -> a.id() == id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Asignación no disponible");
        }
        // Serializa los guardados para la misma asignación antes de consultar la jornada.
        repo.bloquearAsignacion(id);
        Plan plan = plan(correo, id, fecha, true);
        if (!plan.editable() || plan.existe() != editar) {
            throw new IllegalArgumentException(plan.aviso() != null ? plan.aviso()
                    : "El registro cambió. Vuelve a cargar la jornada para continuar.");
        }
        var esperados = plan.filas().stream().map(Fila::alumno).collect(Collectors.toSet());
        if (ids.isEmpty() || ids.size() != estados.size() || ids.size() != observaciones.size()
                || ids.size() != esperados.size() || !esperados.equals(new HashSet<>(ids))) {
            throw new IllegalArgumentException("La lista de alumnos cambió o está incompleta.");
        }
        var cambios = IntStream.range(0, ids.size()).mapToObj(i -> {
            String estado = estados.get(i).toLowerCase(Locale.ROOT);
            String observacion = observaciones.get(i).trim();
            if (!ESTADOS.contains(estado) || observacion.length() > 200) {
                throw new IllegalArgumentException("Revisa los estados y limita cada observación a 200 caracteres.");
            }
            return new Cambio(ids.get(i), estado, observacion);
        }).toList();
        try {
            int registro = editar ? plan.registro() : repo.crear(id, fecha, LocalDateTime.now(LIMA));
            repo.guardarDetalle(registro, cambios, editar);
            repo.auditar(correo, editar ? "ASISTENCIA_CORREGIDA" : "ASISTENCIA_REGISTRADA", registro);
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("Ya existe una jornada para esa asignación y fecha.", e);
        }
    }

    public record Plan(Asignacion asignacion, List<Fila> filas, boolean existe, boolean editable,
                       Integer registro, String aviso) {}
}
