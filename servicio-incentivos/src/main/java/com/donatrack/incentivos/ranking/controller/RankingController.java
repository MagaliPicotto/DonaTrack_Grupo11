package com.donatrack.incentivos.ranking.controller;

import com.donatrack.incentivos.autorizacion.anotaciones.Publico;
import com.donatrack.incentivos.autorizacion.anotaciones.Roles;
import com.donatrack.incentivos.autorizacion.dominio.Rol;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.incentivos.donaciones.client.ClienteServicioDonaciones;
import com.donatrack.incentivos.donaciones.dominio.PersonaDonante;
import com.donatrack.incentivos.ranking.dominio.PosicionRanking;
import com.donatrack.incentivos.ranking.dominio.RankingMes;
import com.donatrack.incentivos.ranking.dto.PosicionRankingResponse;
import com.donatrack.incentivos.ranking.dto.RankingMesResponse;
import com.donatrack.incentivos.ranking.service.GeneradorRanking;
import com.donatrack.incentivos.ranking.service.GestorRanking;

@RestController
@RequestMapping("/ranking")
public class RankingController {

    private static final Logger log = LoggerFactory.getLogger(RankingController.class);

    private final GestorRanking gestorRanking;
    private final GeneradorRanking generadorRanking;
    private final ClienteServicioDonaciones clienteDonaciones;

    public RankingController(
        GestorRanking gestorRanking,
        GeneradorRanking generadorRanking,
        ClienteServicioDonaciones clienteDonaciones
    ) {
        this.gestorRanking = gestorRanking;
        this.generadorRanking = generadorRanking;
        this.clienteDonaciones = clienteDonaciones;
    }

    @Publico
    @GetMapping(params = {"mes", "anio"})
    public RankingMesResponse getRanking(
        @RequestParam int mes,
        @RequestParam int anio,
        @RequestParam(defaultValue = "3") int cantidadPosiciones
    ) {
        return construirRespuestaRanking(gestorRanking.obtenerRanking(mes, anio, cantidadPosiciones));
    }

    @Publico
    @GetMapping(params = "!mes")
    public List<RankingMesResponse> listarRankings() {
        return gestorRanking.listarRankings().stream()
            .map(this::construirRespuestaRanking)
            .toList();
    }

    @Roles(Rol.ADMIN)
    @PostMapping("/generar-periodico")
    public ResponseEntity<Void> generarRankingPeriodico(
        @RequestParam(required = false) Integer mes,
        @RequestParam(required = false) Integer anio
    ) {
        if (mes == null && anio == null) {
            generadorRanking.generarRankingPeriodico();
            return ResponseEntity.ok().build();
        }
        // Un mes ya cerrado (p. ej. para regenerar los que se perdieron): el mes en curso todavía no tiene ranking.
        if (mes == null || anio == null || mes < 1 || mes > 12 || !YearMonth.of(anio, mes).isBefore(YearMonth.now())) {
            return ResponseEntity.badRequest().build();
        }
        generadorRanking.generarRankingMensual(mes, anio);
        return ResponseEntity.ok().build();
    }

    private RankingMesResponse construirRespuestaRanking(RankingMes rankingMes) {
        return new RankingMesResponse(
            rankingMes.getMes(),
            rankingMes.getAnio(),
            rankingMes.getPosiciones().stream().map(this::construirRespuestaPosicion).toList()
        );
    }

    private PosicionRankingResponse construirRespuestaPosicion(PosicionRanking posicionRanking) {
        UUID idPersona = posicionRanking.getPerfilIncentivo().getIdPersona();
        return new PosicionRankingResponse(
            idPersona,
            nombreVisible(idPersona),
            posicionRanking.getPerfilIncentivo().getCategoria().getNombre().name(),
            posicionRanking.getPosicion(),
            posicionRanking.getMisionesCompletadas()
        );
    }

    private String nombreVisible(UUID idPersona) {
        try {
            PersonaDonante persona = clienteDonaciones.obtenerPersona(idPersona);
            if (persona == null) {
                return "";
            }
            return persona.getNombreVisible();
        } catch (RuntimeException e) {
            log.warn("No se pudo obtener el nombre de la persona {}: {}", idPersona, e.getMessage());
            return "";
        }
    }
}
