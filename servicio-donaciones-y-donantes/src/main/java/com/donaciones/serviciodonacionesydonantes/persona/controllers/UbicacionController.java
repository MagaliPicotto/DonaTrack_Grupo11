package com.donaciones.serviciodonacionesydonantes.persona.controllers;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Publico;
import com.donaciones.serviciodonacionesydonantes.persona.models.Ciudad;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/** Catálogo de ubicaciones precargado (comun.provincia / comun.ciudad): lo usan los formularios de dirección. */
@RestController
@RequestMapping("/ubicaciones")
public class UbicacionController {

    @PersistenceContext
    private EntityManager em;

    @Operation(summary = "Ciudades por provincia",
        description = "Mapa provincia → ciudades del catálogo. Una dirección solo se puede guardar con una ciudad de este catálogo.")
    @Publico
    @GetMapping
    public Map<String, List<String>> porProvincia() {
        List<Ciudad> ciudades = em.createQuery(
            "select c from Ciudad c order by c.provincia.nombre, c.nombre", Ciudad.class).getResultList();
        Map<String, List<String>> resultado = new LinkedHashMap<>();
        for (Ciudad ciudad : ciudades) {
            if (ciudad.getProvincia() == null || ciudad.getNombre().startsWith("Sin ")
                    || ciudad.getProvincia().getNombre().startsWith("Sin ")) {
                continue;
            }
            resultado.computeIfAbsent(ciudad.getProvincia().getNombre(), k -> new java.util.ArrayList<>()).add(ciudad.getNombre());
        }
        return resultado;
    }
}
