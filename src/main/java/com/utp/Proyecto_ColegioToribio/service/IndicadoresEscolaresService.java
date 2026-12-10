package com.utp.Proyecto_ColegioToribio.service;

import org.springframework.stereotype.Service;

import com.utp.Proyecto_ColegioToribio.repository.IndicadoresEscolaresRepository;
import com.utp.Proyecto_ColegioToribio.repository.IndicadoresEscolaresRepository.Indicadores;

@Service
public class IndicadoresEscolaresService {

    private final IndicadoresEscolaresRepository indicadores;

    public IndicadoresEscolaresService(IndicadoresEscolaresRepository indicadores) {
        this.indicadores = indicadores;
    }

    public Indicadores indicadores() {
        return indicadores.consultar();
    }
}
