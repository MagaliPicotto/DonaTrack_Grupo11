package com.donaciones.serviciodonacionesydonantes.seed;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.donaciones.serviciodonacionesydonantes.persona.models.Ciudad;
import com.donaciones.serviciodonacionesydonantes.persona.models.Pais;
import com.donaciones.serviciodonacionesydonantes.persona.models.Provincia;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Seed: carga el catálogo de ubicaciones (comun.pais / provincia / ciudad) que usan las direcciones.
 * Agrega solo lo que falta, así que convive con ubicaciones cargadas a mano.
 * Corre antes de que arranque el servidor web, para que ningún alta encuentre el catálogo vacío.
 */
@Component
public class UbicacionesSeed implements SmartInitializingSingleton {

    private static final Map<String, Map<String, List<String>>> CATALOGO = Map.of(
        "Argentina", Map.of(
            "Buenos Aires", List.of("CABA", "La Plata", "Mar del Plata", "Bahía Blanca"),
            "Córdoba", List.of("Córdoba", "Villa Carlos Paz"),
            "Santa Fe", List.of("Rosario", "Santa Fe"),
            "Mendoza", List.of("Mendoza")
        )
    );

    @PersistenceContext
    private EntityManager em;

    private final TransactionTemplate transaccion;

    public UbicacionesSeed(TransactionTemplate transaccion) {
        this.transaccion = transaccion;
    }

    @Override
    public void afterSingletonsInstantiated() {
        transaccion.executeWithoutResult(estado -> CATALOGO.forEach((nombrePais, provincias) -> {
            Pais pais = buscarPais(nombrePais);
            provincias.forEach((nombreProvincia, ciudades) -> {
                Provincia provincia = buscarProvincia(nombreProvincia, pais);
                ciudades.forEach(nombreCiudad -> buscarCiudad(nombreCiudad, provincia));
            });
        }));
    }

    private Pais buscarPais(String nombre) {
        return em.createQuery("select p from Pais p where p.nombre = :nombre", Pais.class)
            .setParameter("nombre", nombre)
            .getResultStream().findFirst()
            .orElseGet(() -> persistir(new Pais(nombre)));
    }

    private Provincia buscarProvincia(String nombre, Pais pais) {
        return em.createQuery("select p from Provincia p where p.nombre = :nombre and p.pais = :pais", Provincia.class)
            .setParameter("nombre", nombre)
            .setParameter("pais", pais)
            .getResultStream().findFirst()
            .orElseGet(() -> persistir(new Provincia(nombre, pais)));
    }

    private Ciudad buscarCiudad(String nombre, Provincia provincia) {
        return em.createQuery("select c from Ciudad c where c.nombre = :nombre and c.provincia = :provincia", Ciudad.class)
            .setParameter("nombre", nombre)
            .setParameter("provincia", provincia)
            .getResultStream().findFirst()
            .orElseGet(() -> persistir(new Ciudad(nombre, provincia)));
    }

    private <T> T persistir(T entidad) {
        em.persist(entidad);
        return entidad;
    }
}
