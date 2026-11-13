package com.donatrack.cliente.publico.api.mock;

import java.util.List;
import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.donatrack.cliente.publico.api.RankingPublicoApi;
import com.donatrack.cliente.publico.api.dto.PosicionRanking;

/** Mock de RankingPublicoApi. Categorías reales de incentivos: Colaborador, Sostenedor, Transformador. */
@Component
@ConditionalOnProperty(name = "app.publico.ranking", havingValue = "mock", matchIfMissing = true)
public class RankingPublicoApiMock implements RankingPublicoApi {

    @Override
    public List<PosicionRanking> top3DelMes() {
        return List.of(
                new PosicionRanking(UUID.fromString("b0000000-0000-4000-8000-000000000001"), "Lucía Fernández", "Transformador", 1, 7),
                new PosicionRanking(UUID.fromString("b0000000-0000-4000-8000-000000000002"), "Ana Pérez", "Sostenedor", 2, 5),
                new PosicionRanking(UUID.fromString("b0000000-0000-4000-8000-000000000003"), "Martín Gómez", "Colaborador", 3, 3));
    }

}
