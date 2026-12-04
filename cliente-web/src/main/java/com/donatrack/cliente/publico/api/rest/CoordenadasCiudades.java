package com.donatrack.cliente.publico.api.rest;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Coordenadas del centro de cada ciudad, para ubicar entidades en el mapa público. Es un parche mientras el
 * backend no guarde lat/long de las direcciones (pendiente de refactor): las ciudades que no están acá no aparecen
 * en el mapa. Son las ciudades del seed de ubicaciones de donaciones (incluido el AMBA).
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
            Map.entry("capital federal", new Coordenada(-34.6037, -58.3816)),
            Map.entry("ciudad de buenos aires", new Coordenada(-34.6037, -58.3816)),
            Map.entry("vicente lopez", new Coordenada(-34.5265, -58.4792)),
            Map.entry("san isidro", new Coordenada(-34.4708, -58.5129)),
            Map.entry("san fernando", new Coordenada(-34.4417, -58.5594)),
            Map.entry("tigre", new Coordenada(-34.4260, -58.5797)),
            Map.entry("general san martin", new Coordenada(-34.5750, -58.5372)),
            Map.entry("tres de febrero", new Coordenada(-34.6050, -58.5630)),
            Map.entry("hurlingham", new Coordenada(-34.5884, -58.6393)),
            Map.entry("san miguel", new Coordenada(-34.5426, -58.7120)),
            Map.entry("jose c. paz", new Coordenada(-34.5150, -58.7680)),
            Map.entry("malvinas argentinas", new Coordenada(-34.4950, -58.7000)),
            Map.entry("pilar", new Coordenada(-34.4587, -58.9142)),
            Map.entry("escobar", new Coordenada(-34.3486, -58.7928)),
            Map.entry("ituzaingo", new Coordenada(-34.6582, -58.6672)),
            Map.entry("moron", new Coordenada(-34.6534, -58.6198)),
            Map.entry("la matanza", new Coordenada(-34.6770, -58.5630)),
            Map.entry("merlo", new Coordenada(-34.6653, -58.7276)),
            Map.entry("moreno", new Coordenada(-34.6506, -58.7897)),
            Map.entry("ezeiza", new Coordenada(-34.8540, -58.5230)),
            Map.entry("esteban echeverria", new Coordenada(-34.8136, -58.4636)),
            Map.entry("avellaneda", new Coordenada(-34.6625, -58.3653)),
            Map.entry("lanus", new Coordenada(-34.7006, -58.3920)),
            Map.entry("lomas de zamora", new Coordenada(-34.7600, -58.4060)),
            Map.entry("almirante brown", new Coordenada(-34.8000, -58.3900)),
            Map.entry("quilmes", new Coordenada(-34.7206, -58.2546)),
            Map.entry("berazategui", new Coordenada(-34.7650, -58.2120)),
            Map.entry("florencio varela", new Coordenada(-34.8270, -58.3950)),
            Map.entry("san miguel de tucuman", new Coordenada(-26.8083, -65.2176)),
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
