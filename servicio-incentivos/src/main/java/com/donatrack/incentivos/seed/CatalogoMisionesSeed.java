package com.donatrack.incentivos.seed;

import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.donatrack.incentivos.misiones.dominio.Categoria;
import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;
import com.donatrack.incentivos.misiones.dominio.Insignia;
import com.donatrack.incentivos.misiones.dominio.strategy.Completitud;
import com.donatrack.incentivos.misiones.dominio.strategy.DonacionesExitosas;
import com.donatrack.incentivos.misiones.dominio.strategy.HabilDonador;
import com.donatrack.incentivos.misiones.dominio.strategy.Racha;
import com.donatrack.incentivos.misiones.repository.CategoriaDonanteRepository;

/** Seed: si la base no tiene categorías, carga el catálogo inicial de categorías, misiones e insignias. */
@Component
public class CatalogoMisionesSeed implements ApplicationRunner {

    private final CategoriaDonanteRepository repositorio;

    public CatalogoMisionesSeed(CategoriaDonanteRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (repositorio.count() == 0) {
            // Se guardan en orden: el id define el orden de las categorías.
            categoriasIniciales().forEach(repositorio::save);
        }
    }

    /** Catálogo inicial. Las misiones de cada categoría están en el orden en que se asignan. */
    public static List<CategoriaDonante> categoriasIniciales() {
        CategoriaDonante colaborador = new CategoriaDonante(
            Categoria.COLABORADOR,
            List.of(
                new HabilDonador("Primer gran aporte", new Insignia("Manos generosas"), 5),
                new Racha("Donante constante", new Insignia("Constancia solidaria"), 2)
            )
        );
        CategoriaDonante sostenedor = new CategoriaDonante(
            Categoria.SOSTENEDOR,
            List.of(
                new DonacionesExitosas("Entregas cumplidas", new Insignia("Entrega segura"), 2),
                new Completitud("Diversidad solidaria", new Insignia("Aporta en variedad"), 2)
            )
        );
        CategoriaDonante transformador = new CategoriaDonante(
            Categoria.TRANSFORMADOR,
            List.of(
                new Racha("Compromiso sostenido", new Insignia("Impacto sostenido"), 4),
                new DonacionesExitosas("Trayectoria ejemplar", new Insignia("Donante referente"), 4)
            )
        );

        return List.of(colaborador, sostenedor, transformador);
    }
}
