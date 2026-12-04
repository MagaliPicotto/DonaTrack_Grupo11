package com.donaciones.serviciodonacionesydonantes.seed;

import static java.util.Map.entry;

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

    // Map.of admite hasta 10 entradas: las 23 provincias argentinas van con Map.ofEntries (CABA está en Buenos Aires).
    private static final Map<String, Map<String, List<String>>> CATALOGO = Map.of(
        "Argentina", Map.ofEntries(
            entry("Buenos Aires", List.of("CABA", "La Plata", "Mar del Plata", "Bahía Blanca", "Tandil", "Quilmes",
                "Morón", "San Isidro", "Lomas de Zamora", "Pilar", "Avellaneda", "Lanús", "La Matanza",
                "Tres de Febrero", "Vicente López", "General San Martín", "Hurlingham", "Ituzaingó", "San Miguel",
                "Tigre", "San Fernando", "Merlo", "Moreno", "Almirante Brown", "Berazategui", "Florencio Varela",
                "Esteban Echeverría")),
            entry("Catamarca", List.of("San Fernando del Valle de Catamarca", "Andalgalá", "Belén")),
            entry("Chaco", List.of("Resistencia", "Presidencia Roque Sáenz Peña", "Villa Ángela")),
            entry("Chubut", List.of("Rawson", "Comodoro Rivadavia", "Trelew", "Puerto Madryn", "Esquel")),
            entry("Córdoba", List.of("Córdoba", "Villa Carlos Paz", "Río Cuarto", "Villa María", "San Francisco")),
            entry("Corrientes", List.of("Corrientes", "Goya", "Paso de los Libres")),
            entry("Entre Ríos", List.of("Paraná", "Concordia", "Gualeguaychú", "Concepción del Uruguay")),
            entry("Formosa", List.of("Formosa", "Clorinda")),
            entry("Jujuy", List.of("San Salvador de Jujuy", "Palpalá", "Humahuaca")),
            entry("La Pampa", List.of("Santa Rosa", "General Pico")),
            entry("La Rioja", List.of("La Rioja", "Chilecito")),
            entry("Mendoza", List.of("Mendoza", "San Rafael", "Godoy Cruz", "Luján de Cuyo")),
            entry("Misiones", List.of("Posadas", "Oberá", "Puerto Iguazú", "Eldorado")),
            entry("Neuquén", List.of("Neuquén", "San Martín de los Andes", "Cutral Có", "Zapala")),
            entry("Río Negro", List.of("Viedma", "San Carlos de Bariloche", "General Roca", "Cipolletti")),
            entry("Salta", List.of("Salta", "San Ramón de la Nueva Orán", "Tartagal", "Cafayate")),
            entry("San Juan", List.of("San Juan", "Caucete", "Rivadavia")),
            entry("San Luis", List.of("San Luis", "Villa Mercedes", "Merlo")),
            entry("Santa Cruz", List.of("Río Gallegos", "Caleta Olivia", "El Calafate")),
            entry("Santa Fe", List.of("Rosario", "Santa Fe", "Rafaela", "Venado Tuerto", "Reconquista")),
            entry("Santiago del Estero", List.of("Santiago del Estero", "La Banda", "Termas de Río Hondo")),
            entry("Tierra del Fuego", List.of("Ushuaia", "Río Grande", "Tolhuin")),
            entry("Tucumán", List.of("San Miguel de Tucumán", "Yerba Buena", "Tafí Viejo", "Concepción"))
        ),
        "Uruguay", Map.of(
            "Montevideo", List.of("Montevideo"),
            "Canelones", List.of("Canelones", "Las Piedras", "Ciudad de la Costa"),
            "Maldonado", List.of("Maldonado", "Punta del Este")
        ),
        "Chile", Map.of(
            "Región Metropolitana", List.of("Santiago", "Puente Alto", "Maipú"),
            "Valparaíso", List.of("Valparaíso", "Viña del Mar")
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
