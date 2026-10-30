package com.donatrack.incentivos.ranking.service;

import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import org.springframework.context.annotation.Lazy;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.donatrack.incentivos.ranking.dominio.RankingMes;
import com.donatrack.incentivos.ranking.repository.RankingMesRepository;

@Service
public class GestorRanking {

    private final RankingMesRepository rankings;
    private GeneradorRanking generadorRanking;

    public GestorRanking(RankingMesRepository rankings, @Lazy GeneradorRanking generadorRanking) {
        this.rankings = rankings;
        this.generadorRanking = generadorRanking;
    }

    // Publico solo para resolver la dependencia circular en tests que instancian
    // las clases a mano (sin el contenedor de Spring, que la resuelve via @Lazy).
    public void setGeneradorRanking(GeneradorRanking generadorRanking) {
        this.generadorRanking = generadorRanking;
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

    /** El ranking de un mes recién existe cuando el mes cerró; para el mes en curso o uno futuro no hay posiciones. */
    public RankingMes obtenerRanking(int mes, int anio, int cantidadPosiciones) {
        if (!YearMonth.of(anio, mes).isBefore(YearMonth.now())) {
            return new RankingMes(mes, anio, List.of());
        }

        return new RankingMes(mes, anio, buscarOGenerar(mes, anio).obtenerPosiciones(cantidadPosiciones));
    }

    /** Posición del donante en el último ranking cerrado (el del mes anterior). */
    public Integer obtenerPosicionRankingActual(UUID idPersona) {
        YearMonth mesCerrado = YearMonth.now().minusMonths(1);
        return buscarOGenerar(mesCerrado.getMonthValue(), mesCerrado.getYear()).obtenerNumeroRanking(idPersona);
    }

    // Si el job del día 1 no llegó a correr, el ranking del mes cerrado se genera en el momento.
    private RankingMes buscarOGenerar(int mes, int anio) {
        return rankings.findByMesAndAnio(mes, anio)
            .orElseGet(() -> generadorRanking.generarRankingMensual(mes, anio));
    }
}
