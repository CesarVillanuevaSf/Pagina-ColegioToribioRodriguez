package com.utp.Proyecto_ColegioToribio.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;

import com.utp.Proyecto_ColegioToribio.dto.ActividadForm;
import com.utp.Proyecto_ColegioToribio.model.ActividadEscolar;
import com.utp.Proyecto_ColegioToribio.repository.AgendaRepository;

@Service
public class AgendaService {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private final AgendaRepository agenda;

    public AgendaService(AgendaRepository agenda) {
        this.agenda = agenda;
    }

    public List<ActividadEscolar> listar(boolean administrador) {
        return agenda.listar(administrador, LocalDateTime.now(LIMA));
    }

    public boolean horarioValido(ActividadForm formulario) {
        return formulario.fin().isAfter(formulario.inicio())
                && formulario.inicio().isAfter(LocalDateTime.now(LIMA));
    }

    public void crear(ActividadForm formulario) {
        agenda.crear(formulario);
    }

    public void cancelar(int id) {
        agenda.cancelar(id, LocalDateTime.now(LIMA));
    }

    public void finalizarVencidas() {
        agenda.finalizarVencidas(LocalDateTime.now(LIMA));
    }
}
