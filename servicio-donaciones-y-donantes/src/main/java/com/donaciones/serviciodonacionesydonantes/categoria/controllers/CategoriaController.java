package com.donaciones.serviciodonacionesydonantes.categoria.controllers;

import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Publico;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Roles;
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

    @Publico
    @GetMapping
    public ResponseEntity<List<Categoria>> obtenerTodas() {
        return ResponseEntity.ok(gestorCategoria.getCategorias());
    }

    @Roles({Rol.ADMIN, Rol.SERVICIO})
    @PostMapping
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = {
            @ExampleObject(name = "Higiene", value = SwaggerExamples.CATEGORIA),
            @ExampleObject(name = "Útiles escolares", value = SwaggerExamples.CATEGORIA_UTILES)
        }
    ))
    public ResponseEntity<Categoria> crear(@RequestBody CategoriaDto dto) {
        Categoria categoria = gestorCategoria.crearCategoria(dto);
        if (categoria == null) return ResponseEntity.status(409).build();
        return ResponseEntity.status(201).body(categoria);
    }

    @Publico
    @GetMapping("/{nombre}/subcategorias")
    public ResponseEntity<List<Subcategoria>> obtenerSubcategorias(
            @Parameter(example = "Alimentos") @PathVariable String nombre) {
        List<Subcategoria> subcategorias = gestorCategoria.obtenerSubcategorias(nombre);
        if (subcategorias == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(subcategorias);
    }

    @Roles({Rol.ADMIN, Rol.SERVICIO})
    @PostMapping("/{nombre}/subcategorias")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = {
            @ExampleObject(name = "Fideos", value = SwaggerExamples.SUBCATEGORIA_FIDEOS),
            @ExampleObject(name = "Aceite", value = SwaggerExamples.SUBCATEGORIA_ACEITE)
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
