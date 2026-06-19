package com.donatrack.incentivos.misiones.dominio;

import java.util.List;

import org.springframework.stereotype.Component;

import com.donatrack.incentivos.misiones.dominio.strategy.Completitud;
import com.donatrack.incentivos.misiones.dominio.strategy.DonacionesExitosas;
import com.donatrack.incentivos.misiones.dominio.strategy.HabilDonador;
import com.donatrack.incentivos.misiones.dominio.strategy.Racha;

@Component
public class CatalogoMisiones {

    private List<CategoriaDonante> categoriasDonante;

    public CatalogoMisiones() {
        CategoriaDonante colaborador = new CategoriaDonante(
            1,
            Categoria.COLABORADOR,
            List.of(
                new HabilDonador("Primer gran aporte", new Insignia("Manos generosas"), 5),
                new Racha("Donante constante", new Insignia("Constancia solidaria"), 2)
            )
        );
        CategoriaDonante sostenedor = new CategoriaDonante(
            2,
            Categoria.SOSTENEDOR,
            List.of(
                new DonacionesExitosas("Entregas cumplidas", new Insignia("Entrega segura"), 2),
                new Completitud("Diversidad solidaria", new Insignia("Aporta en variedad"), 2)
            )
        );
        CategoriaDonante transformador = new CategoriaDonante(
            3,
            Categoria.TRANSFORMADOR,
            List.of(
                new Racha("Compromiso sostenido", new Insignia("Impacto sostenido"), 4),
                new DonacionesExitosas("Trayectoria ejemplar", new Insignia("Donante referente"), 4)
            )
        );

        this.categoriasDonante = List.of(colaborador, sostenedor, transformador);
    }

    public List<CategoriaDonante> getCategoriasDonante() {
        return categoriasDonante;
    }

    public void setCategoriasDonante(List<CategoriaDonante> categoriasDonante) {
        this.categoriasDonante = List.copyOf(categoriasDonante);
    }

    public CategoriaDonante primeraCategoria() {
        return categoriasDonante.isEmpty() ? null : categoriasDonante.get(0);
    }

    public CategoriaDonante siguienteCategoria(CategoriaDonante categoriaActual) {
        for (int i = 0; i < categoriasDonante.size(); i++) {
            if (categoriasDonante.get(i).getNombre() == categoriaActual.getNombre() && i + 1 < categoriasDonante.size()) {
                return categoriasDonante.get(i + 1);
            }
        }

        return null;
    }
}
