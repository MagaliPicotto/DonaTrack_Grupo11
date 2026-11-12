package com.donatrack.incentivos.ranking.repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.donatrack.incentivos.ranking.dominio.RankingMes;

/** Doble del repositorio para tests sin base de datos. */
public class RankingMesRepositoryEnMemoria implements RankingMesRepository {

    private final List<RankingMes> rankings = new ArrayList<>();

    @Override
    public RankingMes save(RankingMes ranking) {
        rankings.add(ranking);
        return ranking;
    }

    @Override
    public Optional<RankingMes> findByMesAndAnio(int mes, int anio) {
        return rankings.stream()
            .filter(ranking -> ranking.getMes() == mes && ranking.getAnio() == anio)
            .findFirst();
    }

    @Override
    public List<RankingMes> findAllByOrderByAnioDescMesDesc() {
        return rankings.stream()
            .sorted(Comparator.comparingInt(RankingMes::getAnio).reversed()
                .thenComparing(Comparator.comparingInt(RankingMes::getMes).reversed()))
            .toList();
    }
}
