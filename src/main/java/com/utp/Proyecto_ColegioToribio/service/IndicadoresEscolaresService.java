package com.utp.Proyecto_ColegioToribio.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;

import com.utp.Proyecto_ColegioToribio.repository.IndicadoresEscolaresRepository;
import com.utp.Proyecto_ColegioToribio.repository.IndicadoresEscolaresRepository.AsistenciaSeccion;
import com.utp.Proyecto_ColegioToribio.repository.IndicadoresEscolaresRepository.Indicadores;

@Service
public class IndicadoresEscolaresService {

    private final IndicadoresEscolaresRepository indicadores;

    public IndicadoresEscolaresService(IndicadoresEscolaresRepository indicadores) {
        this.indicadores = indicadores;
    }

    public List<AsistenciaSeccion> asistenciaPorSeccion(LocalDate fecha) {
        return indicadores.asistenciaPorSeccion(fecha);
    }

    public Indicadores indicadores() {
        return indicadores.consultar();
    }
}
