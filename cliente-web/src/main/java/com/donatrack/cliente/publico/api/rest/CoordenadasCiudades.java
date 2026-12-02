package com.donatrack.cliente.publico.api.rest;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Coordenadas del centro de cada ciudad, para ubicar entidades en el mapa público. Es un parche mientras el
 * backend no guarde lat/long de las direcciones (pendiente de refactor): las ciudades que no están acá no aparecen
 * en el mapa. Son las ciudades del seed de ubicaciones de donaciones.
 */
final class CoordenadasCiudades {

    record Coordenada(double latitud, double longitud) {
    }

    private static final Coordenada CABA = new Coordenada(-34.6037, -58.3816);

    private static final Map<String, Coordenada> POR_CIUDAD = Map.ofEntries(
            Map.entry("caba", CABA),
            Map.entry("ciudad autonoma de buenos aires", CABA),
            Map.entry("buenos aires", CABA),
            Map.entry("la plata", new Coordenada(-34.9205, -57.9536)),
            Map.entry("mar del plata", new Coordenada(-38.0055, -57.5426)),
            Map.entry("bahia blanca", new Coordenada(-38.7196, -62.2724)),
            Map.entry("cordoba", new Coordenada(-31.4201, -64.1888)),
            Map.entry("villa carlos paz", new Coordenada(-31.4241, -64.4978)),
            Map.entry("rosario", new Coordenada(-32.9442, -60.6505)),
            Map.entry("santa fe", new Coordenada(-31.6333, -60.7)),
            Map.entry("mendoza", new Coordenada(-32.8895, -68.8458)));

    private CoordenadasCiudades() {
    }

    static Optional<Coordenada> de(String ciudad) {
        return ciudad == null ? Optional.empty() : Optional.ofNullable(POR_CIUDAD.get(normalizar(ciudad)));
    }

    /** La k-ésima entidad de una misma ciudad (k desde 0) se corre en espiral para que los marcadores no se tapen. */
    static Coordenada desplazada(Coordenada centro, int k) {
        if (k == 0) {
            return centro;
        }
        double angulo = k * 2.399963; // ángulo áureo: reparte los puntos parejo
        double radio = 0.006 * Math.sqrt(k);
        return new Coordenada(centro.latitud() + radio * Math.sin(angulo), centro.longitud() + radio * Math.cos(angulo));
    }

    /** Clave de la ciudad sin tildes ni mayúsculas ("Córdoba" y "cordoba" son la misma). */
    static String normalizar(String texto) {
        String sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT).trim();
    }

}
