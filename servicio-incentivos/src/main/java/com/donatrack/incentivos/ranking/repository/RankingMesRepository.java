package com.donatrack.incentivos.ranking.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.Repository;

import com.donatrack.incentivos.ranking.dominio.RankingMes;

/** Solo los métodos que se usan, para poder reemplazarlo por uno en memoria en los tests. */
public interface RankingMesRepository extends Repository<RankingMes, Long> {

    RankingMes save(RankingMes ranking);

    Optional<RankingMes> findByMesAndAnio(int mes, int anio);

    List<RankingMes> findAllByOrderByAnioDescMesDesc();
}
