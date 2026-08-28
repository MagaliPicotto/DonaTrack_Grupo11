package com.donatrack.incentivos.misiones.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.donatrack.incentivos.donaciones.client.ClienteServicioDonaciones;
import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.misiones.dominio.MisionAsignada;
import com.donatrack.incentivos.perfil.dominio.Documento;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;
import com.donatrack.incentivos.perfil.service.GestorPerfilesIncentivoService;

@Service
public class AdministradorProgreso {

    private final GestorPerfilesIncentivoService gestorPerfilesIncentivoService;
    private final ClienteServicioDonaciones clienteDonaciones;

    public AdministradorProgreso(
        GestorPerfilesIncentivoService gestorPerfilesIncentivoService,
        ClienteServicioDonaciones clienteDonaciones
    ) {
        this.gestorPerfilesIncentivoService = gestorPerfilesIncentivoService;
        this.clienteDonaciones = clienteDonaciones;
    }

    @Scheduled(cron = "0 0 0 * * *")
    public void actualizarProgresoPeriodico() {
        for (PerfilIncentivo perfil : gestorPerfilesIncentivoService.getPerfilesIncentivos()) {
            actualizarProgresoMisionActual(perfil.getDocumento());
        }
    }

    public boolean actualizarProgresoMisionActual(Documento documento) {
        PerfilIncentivo perfil = gestorPerfilesIncentivoService.getPerfilIncentivo(documento);
        HistorialDonaciones historial = clienteDonaciones.obtenerDonacionesPersona(documento, null, null);
        MisionAsignada misionActual = perfil.getMisionActual();

        misionActual.medirProgreso(historial);

        return misionActual.verificarPerdidaProgreso();
    }
}
