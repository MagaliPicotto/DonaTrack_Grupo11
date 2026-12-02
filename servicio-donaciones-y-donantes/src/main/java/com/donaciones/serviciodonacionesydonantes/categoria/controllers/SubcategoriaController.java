package com.donaciones.serviciodonacionesydonantes.categoria.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Publico;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.services.GestorCategoria;

/**
 * GET /subcategorias: todas las subcategorías de una vez, cada una con su categoría y unidad de medida. Evita pedir
 * las subcategorías categoría por categoría (una llamada por categoría).
 */
@RestController
@RequestMapping("/subcategorias")
public class SubcategoriaController {

    private final GestorCategoria gestorCategoria;

    public SubcategoriaController(GestorCategoria gestorCategoria) {
        this.gestorCategoria = gestorCategoria;
    }

    @Publico
    @GetMapping
    public ResponseEntity<List<Subcategoria>> obtenerTodas() {
        return ResponseEntity.ok(gestorCategoria.obtenerTodasLasSubcategorias());
    }
}
