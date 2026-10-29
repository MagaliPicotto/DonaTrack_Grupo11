package com.donaciones.serviciodonacionesydonantes.categoria.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.categoria.dto.CategoriaDto;
import com.donaciones.serviciodonacionesydonantes.categoria.dto.SubcategoriaDto;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Categoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.services.GestorCategoria;
import com.donaciones.serviciodonacionesydonantes.config.SwaggerExamples;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;

@RestController
@RequestMapping("/categorias")
public class CategoriaController {
    private final GestorCategoria gestorCategoria;

    public CategoriaController(GestorCategoria gestorCategoria) {
        this.gestorCategoria = gestorCategoria;
    }

    @GetMapping
    public ResponseEntity<List<Categoria>> obtenerTodas() {
        return ResponseEntity.ok(gestorCategoria.getCategorias());
    }

    @PostMapping
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = {
            @ExampleObject(name = "Alimentos", value = SwaggerExamples.CATEGORIA),
            @ExampleObject(name = "Indumentaria", value = SwaggerExamples.CATEGORIA_INDUMENTARIA)
        }
    ))
    public ResponseEntity<Categoria> crear(@RequestBody CategoriaDto dto) {
        Categoria categoria = gestorCategoria.crearCategoria(dto);
        if (categoria == null) return ResponseEntity.status(409).build();
        return ResponseEntity.status(201).body(categoria);
    }

    @GetMapping("/{nombre}/subcategorias")
    public ResponseEntity<List<Subcategoria>> obtenerSubcategorias(
            @Parameter(example = "Alimentos") @PathVariable String nombre) {
        List<Subcategoria> subcategorias = gestorCategoria.obtenerSubcategorias(nombre);
        if (subcategorias == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(subcategorias);
    }

    @PostMapping("/{nombre}/subcategorias")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = {
            @ExampleObject(name = "Leche", value = SwaggerExamples.SUBCATEGORIA_LECHE),
            @ExampleObject(name = "Ropa", value = SwaggerExamples.SUBCATEGORIA_ROPA)
        }
    ))
    public ResponseEntity<Subcategoria> agregarSubcategoria(
            @Parameter(example = "Alimentos") @PathVariable String nombre,
            @RequestBody SubcategoriaDto dto) {
        if (gestorCategoria.obtenerPorNombre(nombre) == null) {
            return ResponseEntity.notFound().build();
        }
        Subcategoria subcategoria = gestorCategoria.agregarSubcategoria(nombre, dto);
        if (subcategoria == null) return ResponseEntity.status(409).build();
        return ResponseEntity.status(201).body(subcategoria);
    }
}
