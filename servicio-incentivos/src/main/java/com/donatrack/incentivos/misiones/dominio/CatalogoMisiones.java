package com.donatrack.incentivos.misiones.dominio;

import java.util.List;

import org.springframework.stereotype.Component;

import com.donatrack.incentivos.misiones.repository.CategoriaDonanteRepository;

/** Recorrido de categorías del donante. Las categorías y sus misiones se leen de la base. */
@Component
public class CatalogoMisiones {

    private final CategoriaDonanteRepository repositorio;

    public CatalogoMisiones(CategoriaDonanteRepository repositorio) {
        this.repositorio = repositorio;
    }

    public List<CategoriaDonante> getCategoriasDonante() {
        return repositorio.findAllByOrderByIdAsc();
    }

    public CategoriaDonante primeraCategoria() {
        List<CategoriaDonante> categoriasDonante = getCategoriasDonante();
        return categoriasDonante.isEmpty() ? null : categoriasDonante.get(0);
    }

    public CategoriaDonante siguienteCategoria(CategoriaDonante categoriaActual) {
        List<CategoriaDonante> categoriasDonante = getCategoriasDonante();
        for (int i = 0; i < categoriasDonante.size(); i++) {
            if (categoriasDonante.get(i).getNombre() == categoriaActual.getNombre() && i + 1 < categoriasDonante.size()) {
                return categoriasDonante.get(i + 1);
            }
        }

        return null;
    }
}
