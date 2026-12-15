package com.logistica.servicio_logistica.conexiones;

import java.text.Normalizer;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.logistica.servicio_logistica.conexiones.dtos.RespuestaGeocode;
import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;

/**
 * Coordenadas aproximadas de las ciudades del AMBA, para cuando el geocoder de Google no responde (clave vencida,
 * sin cuota, sin red). Se usa el centro de la ciudad corrido unos cientos de metros según la calle y el número, así
 * dos direcciones distintas no quedan en el mismo punto y siguen cayendo en el cuadrante correcto.
 */
public final class CoordenadasConocidas {

    /** Corrimiento máximo (en grados, ~900 m) alrededor del centro de la ciudad. */
    private static final double CORRIMIENTO = 0.008;

    private static final Map<String, double[]> CIUDADES = Map.ofEntries(
        Map.entry("caba", new double[] {-34.6037, -58.4116}),
        Map.entry("capital federal", new double[] {-34.6037, -58.4116}),
        Map.entry("ciudad autonoma de buenos aires", new double[] {-34.6037, -58.4116}),
        Map.entry("cdad autonoma de buenos aires", new double[] {-34.6037, -58.4116}),
        Map.entry("ciudad de buenos aires", new double[] {-34.6037, -58.4116}),
        Map.entry("vicente lopez", new double[] {-34.5265, -58.4792}),
        Map.entry("san isidro", new double[] {-34.4708, -58.5129}),
        Map.entry("san fernando", new double[] {-34.4417, -58.5594}),
        Map.entry("tigre", new double[] {-34.4260, -58.5797}),
        Map.entry("general san martin", new double[] {-34.5750, -58.5372}),
        Map.entry("tres de febrero", new double[] {-34.6050, -58.5630}),
        Map.entry("hurlingham", new double[] {-34.5884, -58.6393}),
        Map.entry("san miguel", new double[] {-34.5426, -58.7120}),
        Map.entry("jose c paz", new double[] {-34.5150, -58.7680}),
        Map.entry("malvinas argentinas", new double[] {-34.4950, -58.7000}),
        Map.entry("pilar", new double[] {-34.4587, -58.9142}),
        Map.entry("escobar", new double[] {-34.3486, -58.7928}),
        Map.entry("ituzaingo", new double[] {-34.6582, -58.6672}),
        Map.entry("moron", new double[] {-34.6534, -58.6198}),
        Map.entry("la matanza", new double[] {-34.6770, -58.5630}),
        Map.entry("merlo", new double[] {-34.6653, -58.7276}),
        Map.entry("moreno", new double[] {-34.6506, -58.7897}),
        Map.entry("ezeiza", new double[] {-34.8540, -58.5230}),
        Map.entry("esteban echeverria", new double[] {-34.8136, -58.4636}),
        Map.entry("avellaneda", new double[] {-34.6625, -58.3653}),
        Map.entry("lanus", new double[] {-34.7006, -58.3920}),
        Map.entry("lomas de zamora", new double[] {-34.7600, -58.4060}),
        Map.entry("almirante brown", new double[] {-34.8000, -58.3900}),
        Map.entry("quilmes", new double[] {-34.7206, -58.2546}),
        Map.entry("berazategui", new double[] {-34.7650, -58.2120}),
        Map.entry("florencio varela", new double[] {-34.8270, -58.3950}),
        Map.entry("la plata", new double[] {-34.9214, -57.9545}));

    private CoordenadasConocidas() {
    }

    /** Coordenadas aproximadas de la dirección, o vacío si la ciudad no está en la tabla. */
    public static Optional<RespuestaGeocode> aproximar(Direccion direccion) {
        if (direccion == null) {
            return Optional.empty();
        }
        double[] centro = null;
        for (String candidata : List.of(texto(direccion.getCiudad()), texto(direccion.getProvincia()))) {
            centro = CIUDADES.get(candidata);
            if (centro != null) {
                break;
            }
        }
        if (centro == null) {
            return Optional.empty();
        }
        int semilla = (texto(direccion.getCalle()) + " " + direccion.getNumero()).hashCode();
        double dLat = ((semilla & 0xFFFF) / 65535.0 - 0.5) * 2 * CORRIMIENTO;
        double dLon = (((semilla >>> 16) & 0xFFFF) / 65535.0 - 0.5) * 2 * CORRIMIENTO;
        return Optional.of(new RespuestaGeocode(direccion.formatearDireccion(), centro[0] + dLat, centro[1] + dLon));
    }

    private static String texto(String valor) {
        if (valor == null) {
            return "";
        }
        return Normalizer.normalize(valor, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
            .toLowerCase().replace(".", "").trim();
    }
}
