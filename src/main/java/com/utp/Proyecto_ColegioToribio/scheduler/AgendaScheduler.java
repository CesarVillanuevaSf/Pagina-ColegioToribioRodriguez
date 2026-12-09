package com.utp.Proyecto_ColegioToribio.scheduler;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.utp.Proyecto_ColegioToribio.service.AgendaService;

@Component
@ConditionalOnProperty(name = "colegio.agenda.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class AgendaScheduler {

    private final AgendaService agenda;

    public AgendaScheduler(AgendaService agenda) {
        this.agenda = agenda;
    }

    @Scheduled(cron = "${colegio.agenda.scheduler.cron:0 * * * * *}", zone = "America/Lima")
    public void finalizarActividades() {
        agenda.finalizarVencidas();
    }
}
