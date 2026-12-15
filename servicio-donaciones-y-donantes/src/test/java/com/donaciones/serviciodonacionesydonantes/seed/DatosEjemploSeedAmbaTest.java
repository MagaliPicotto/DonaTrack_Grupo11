package com.donaciones.serviciodonacionesydonantes.seed;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/**
 * Los datos de ejemplo quedan en el AMBA: el broker manda lo de fuera del AMBA a la logística externa,
 * que no entrega, así que una entidad del interior nunca recibiría su donación.
 */
class DatosEjemploSeedAmbaTest {

    private static final Set<String> AMBA = Set.of("CABA", "La Plata", "Avellaneda", "Morón", "Vicente López",
        "Lomas de Zamora", "San Isidro", "Quilmes", "Lanús", "Tigre", "San Miguel", "Florencio Varela",
        "General San Martín", "Hurlingham", "La Matanza", "Pilar", "Berazategui", "San Fernando");

    private static void todasEnElAmba(String lista) throws Exception {
        Field campo = DatosEjemploSeed.class.getDeclaredField(lista);
        campo.setAccessible(true);
        for (Object alta : (List<?>) campo.get(null)) {
            Matcher m = Pattern.compile("\"ciudad\":\"([^\"]+)\"").matcher(alta.toString());
            assertTrue(m.find(), alta.toString());
            assertTrue(AMBA.contains(m.group(1)), lista + ": " + m.group(1) + " no es del AMBA");
        }
    }

    @Test
    void losDonantesSonDelAmba() throws Exception {
        todasEnElAmba("DONANTES");
    }

    @Test
    void lasEntidadesBeneficiariasSonDelAmba() throws Exception {
        todasEnElAmba("ENTIDADES");
    }
}
