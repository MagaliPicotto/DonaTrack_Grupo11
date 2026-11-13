package com.donatrack.cliente.publico.api.rest;

import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.donatrack.cliente.conexiones.ConexionIncentivos;
import com.donatrack.cliente.conexiones.errores.AvisosConexion;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.publico.api.RankingPublicoApi;
import com.donatrack.cliente.publico.api.dto.PosicionRanking;

/**
 * RankingPublicoApi contra incentivos (app.publico.ranking=rest): GET /ranking?mes&anio&cantidadPosiciones=3.
 * Si el ranking del mes todavía no se generó (404) la lista queda vacía y no se avisa nada; cualquier otra falla
 * sale como ConexionException, con su aviso.
 */
@Component
@ConditionalOnProperty(name = "app.publico.ranking", havingValue = "rest")
public class RankingPublicoApiRest implements RankingPublicoApi {

    static final int POSICIONES = 3;

    private final ConexionIncentivos incentivos;
    private final Clock reloj;

    @Autowired
    public RankingPublicoApiRest(ConexionIncentivos incentivos) {
        this(incentivos, Clock.systemDefaultZone());
    }

    RankingPublicoApiRest(ConexionIncentivos incentivos, Clock reloj) {
        this.incentivos = incentivos;
        this.reloj = reloj;
    }

    @Override
    public List<PosicionRanking> top3DelMes() {
        LocalDate hoy = LocalDate.now(reloj);
        Map<String, String> consulta = new LinkedHashMap<>();
        consulta.put("mes", String.valueOf(hoy.getMonthValue()));
        consulta.put("anio", String.valueOf(hoy.getYear()));
        consulta.put("cantidadPosiciones", String.valueOf(POSICIONES));
        try {
            RankingMes ranking = incentivos.sinAviso().getRequest("/ranking", consulta, RankingMes.class);
            return ranking == null || ranking.posiciones() == null ? List.of() : ranking.posiciones();
        } catch (ConexionException e) {
            if (e.getEstado() == 404) {
                return List.of();
            }
            AvisosConexion.agregar(e.getMessage());
            throw e;
        }
    }

    /** RankingMesResponse (solo lo que usa el front). */
    record RankingMes(List<PosicionRanking> posiciones) {
    }

}
