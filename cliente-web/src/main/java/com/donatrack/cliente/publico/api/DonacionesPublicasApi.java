package com.donatrack.cliente.publico.api;

import java.time.LocalDate;
import java.util.List;

import com.donatrack.cliente.publico.api.dto.DonacionEntregada;
import com.donatrack.cliente.publico.api.dto.EstadisticasSistema;
import com.donatrack.cliente.publico.api.dto.FotoEntrega;
import com.donatrack.cliente.publico.api.dto.PuntoMapa;

/** Datos públicos de donaciones. Mock por defecto; cliente REST con app.publico.donaciones=rest. */
public interface DonacionesPublicasApi {

    /** incentivos: GET /estadisticas/sistema?desde&hasta (histórico: desde un piso configurable hasta hoy). */
    EstadisticasSistema estadisticas();

    /** donaciones: GET /donaciones-independientes?estado=ENTREGADO&entregadaDesde= (más recientes primero). */
    List<DonacionEntregada> entregadasDesde(LocalDate desde);

    /** Fotos de recepción (hoy el backend solo expone GET /fotos/recepcion/{nombre}). Más recientes primero. */
    List<FotoEntrega> fotosEntregas(int limite);

    /** Entidades que recibieron donaciones, con coordenadas (pendiente de backend). */
    List<PuntoMapa> puntosMapa();

}
