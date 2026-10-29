package com.donatrack.incentivos.misiones.dominio;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.donatrack.incentivos.misiones.repository.CategoriaDonanteRepository;
import com.donatrack.incentivos.seed.CatalogoMisionesSeed;

/** Catálogo con las categorías del seed, sin base de datos. */
public final class CatalogoMisionesDePrueba {

    private CatalogoMisionesDePrueba() {
    }

    public static CatalogoMisiones crear() {
        CategoriaDonanteRepository repositorio = mock(CategoriaDonanteRepository.class);
        when(repositorio.findAllByOrderByIdAsc()).thenReturn(CatalogoMisionesSeed.categoriasIniciales());
        return new CatalogoMisiones(repositorio);
    }
}
