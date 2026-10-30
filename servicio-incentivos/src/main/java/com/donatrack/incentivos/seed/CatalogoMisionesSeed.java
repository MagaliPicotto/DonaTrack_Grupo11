package com.donatrack.incentivos.seed;

import java.util.List;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

import com.donatrack.incentivos.misiones.dominio.Categoria;
import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;
import com.donatrack.incentivos.misiones.dominio.Insignia;
import com.donatrack.incentivos.misiones.dominio.strategy.Completitud;
import com.donatrack.incentivos.misiones.dominio.strategy.DonacionesExitosas;
import com.donatrack.incentivos.misiones.dominio.strategy.HabilDonador;
import com.donatrack.incentivos.misiones.dominio.strategy.Racha;
import com.donatrack.incentivos.misiones.repository.CategoriaDonanteRepository;

/**
 * Seed: si la base no tiene categorías, carga el catálogo inicial de categorías, misiones e insignias.
 * Corre al terminar de crear los beans y antes de que arranque el servidor web, para que ningún
 * pedido (p. ej. la creación de un perfil) encuentre el catálogo vacío.
 */
@Component
public class CatalogoMisionesSeed implements SmartInitializingSingleton {

    private final CategoriaDonanteRepository repositorio;

    public CatalogoMisionesSeed(CategoriaDonanteRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public void afterSingletonsInstantiated() {
        if (repositorio.count() == 0) {
            // saveAll guarda en una sola transacción y en orden: el id define el orden de las categorías.
            repositorio.saveAll(categoriasIniciales());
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
