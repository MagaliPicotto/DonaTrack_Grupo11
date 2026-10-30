package com.donaciones.serviciodonacionesydonantes.persona.repositories.jpa;

import java.util.List;

import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.persona.models.Ciudad;
import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;

import jakarta.persistence.EntityManager;
import jakarta.persistence.FlushModeType;
import jakarta.persistence.PersistenceContext;

/**
 * Enlaza la {@link Direccion} con la fila real de {@code comun.ciudad} a partir de los textos
 * ciudad / provincia / país. El catálogo se precarga a mano: si la ubicación no existe se rechaza,
 * nunca se crea.
 */
@Component
public class UbicacionResolver {

    @PersistenceContext
    private EntityManager em;

    /**
     * @throws IllegalArgumentException si no hay dirección, si falta ciudad, provincia o país, o si la ubicación
     *         no está en el catálogo (toda persona tiene dirección y toda dirección tiene ciudad).
     */
    public void resolver(Direccion direccion) {
        if (direccion == null) {
            throw new IllegalArgumentException("La dirección es obligatoria");
        }

        Ciudad actual = direccion.entidadCiudad();
        if (actual != null && actual.getId() != null) {
            return; // ya viene del catálogo
        }

        String ciudad = limpiar(direccion.getCiudad());
        String provincia = limpiar(direccion.getProvincia());
        String pais = limpiar(direccion.getPais());

        if (ciudad == null || provincia == null || pais == null) {
            throw new IllegalArgumentException("La dirección debe indicar ciudad, provincia y país");
        }

        List<Ciudad> encontradas = em.createQuery(
                "select c from Ciudad c"
                        + " where lower(c.nombre) = lower(:ciudad)"
                        + " and lower(c.provincia.nombre) = lower(:provincia)"
                        + " and lower(c.provincia.pais.nombre) = lower(:pais)", Ciudad.class)
                .setParameter("ciudad", ciudad)
                .setParameter("provincia", provincia)
                .setParameter("pais", pais)
                .setFlushMode(FlushModeType.COMMIT)
                .setMaxResults(1)
                .getResultList();

        if (encontradas.isEmpty()) {
            throw new IllegalArgumentException(
                    "La ubicación no existe en el catálogo: " + ciudad + ", " + provincia + ", " + pais);
        }
        direccion.asignarCiudad(encontradas.get(0));
    }

    private static String limpiar(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }
}
