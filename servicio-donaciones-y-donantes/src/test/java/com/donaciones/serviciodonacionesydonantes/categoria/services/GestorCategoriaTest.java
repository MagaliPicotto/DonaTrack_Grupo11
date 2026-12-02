package com.donaciones.serviciodonacionesydonantes.categoria.services;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.repositories.CategoriaRepository;
import com.donaciones.serviciodonacionesydonantes.categoria.repositories.SubcategoriaRepository;

class GestorCategoriaTest {

    private final CategoriaRepository categorias = mock(CategoriaRepository.class);
    private final SubcategoriaRepository subcategorias = mock(SubcategoriaRepository.class);
    private final GestorCategoria gestor = new GestorCategoria(categorias, subcategorias);

    @Test
    void todasLasSubcategoriasSalenDeUnaSolaConsulta() {
        List<Subcategoria> todas = List.of(mock(Subcategoria.class), mock(Subcategoria.class));
        when(subcategorias.listarTodas()).thenReturn(todas);

        assertSame(todas, gestor.obtenerTodasLasSubcategorias());
        // No recorre las categorías pidiendo las subcategorías de cada una.
        verify(subcategorias, never()).listarPorCategoria(any());
        verify(categorias, never()).buscarTodas();
    }
}
