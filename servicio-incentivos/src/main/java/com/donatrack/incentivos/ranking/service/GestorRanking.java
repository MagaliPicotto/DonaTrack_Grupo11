package com.donatrack.incentivos.ranking.service;

import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.donatrack.incentivos.excepciones.NoEncontradoException;
import com.donatrack.incentivos.ranking.dominio.RankingMes;
import com.donatrack.incentivos.ranking.repository.RankingMesRepository;

@Service
public class GestorRanking {

    private final RankingMesRepository rankings;

    public GestorRanking(RankingMesRepository rankings) {
        this.rankings = rankings;
    }

    /** Guarda el ranking de un mes cerrado. Si ese mes ya estaba guardado, no se regenera: se devuelve el existente. */
    public RankingMes agregarRankingMensual(RankingMes rankingMes) {
        return rankings.findByMesAndAnio(rankingMes.getMes(), rankingMes.getAnio())
            .orElseGet(() -> guardarSiNoExiste(rankingMes));
    }

    // Si otro pedido lo guardó entre la búsqueda y el guardado, choca con UNIQUE (mes, anio): se usa el guardado.
    private RankingMes guardarSiNoExiste(RankingMes rankingMes) {
        try {
            return rankings.save(rankingMes);
        } catch (DataIntegrityViolationException e) {
            return rankings.findByMesAndAnio(rankingMes.getMes(), rankingMes.getAnio()).orElseThrow(() -> e);
        }
    }

    /** El ranking de un mes se lee de lo ya persistido. Si ese mes no está guardado, no se genera. */
    public RankingMes obtenerRanking(int mes, int anio, int cantidadPosiciones) {
        RankingMes rankingMes = rankings.findByMesAndAnio(mes, anio)
            .orElseThrow(() -> new NoEncontradoException("No existe un ranking persistido para " + mes + "/" + anio));
        return new RankingMes(mes, anio, rankingMes.obtenerPosiciones(cantidadPosiciones));
    }

    /** Rankings ya guardados, del más reciente al más viejo. No genera ninguno. */
    public List<RankingMes> listarRankings() {
        return rankings.findAllByOrderByAnioDescMesDesc();
    }

    /** Posición del donante en el último ranking cerrado, si ese mes ya está persistido. */
    public Integer obtenerPosicionRankingActual(UUID idPersona) {
        YearMonth mesCerrado = YearMonth.now().minusMonths(1);
        return rankings.findByMesAndAnio(mesCerrado.getMonthValue(), mesCerrado.getYear())
            .map(ranking -> ranking.obtenerNumeroRanking(idPersona))
            .orElse(null);
    }
}
