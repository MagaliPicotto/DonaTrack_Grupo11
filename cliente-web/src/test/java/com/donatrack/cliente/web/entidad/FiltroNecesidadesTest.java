package com.donatrack.cliente.web.entidad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.donatrack.cliente.web.entidad.EntidadApi.Necesidad;

/** Filtro y orden de «Mis necesidades». */
class FiltroNecesidadesTest {

    private static Necesidad nec(String descripcion, String subcategoria, String tipo, int cubierta, int solicitada) {
        return new Necesidad("id-" + descripcion, "NEC-" + descripcion, descripcion, subcategoria, "unidades",
                solicitada, cubierta, tipo, "Mensual", "MENSUAL", "info");
    }

    private final Necesidad lapices = nec("Lápices", "Útiles escolares", "Recurrente", 10, 100);
    private final Necesidad leche = nec("Leche", "Lácteos", "Extraordinaria", 50, 50);
    private final Necesidad mochilas = nec("Mochilas", "Útiles escolares", "Recurrente", 30, 60);
    private final List<Necesidad> todas = List.of(lapices, leche, mochilas);

    private static List<String> nombres(List<Necesidad> lista) {
        return lista.stream().map(Necesidad::descripcion).toList();
    }

    @Test
    void sinFiltro_quedanTodasEnElOrdenQueLlegan() {
        FiltroNecesidades f = new FiltroNecesidades(null, "", null, null);
        assertEquals(List.of("Lápices", "Leche", "Mochilas"), nombres(f.aplicar(todas)));
        assertFalse(f.activo());
    }

    @Test
    void porDefectoDeLaUltimaCargadaALaPrimera_lasSinFechaAlFinal() {
        java.time.LocalDateTime ayer = java.time.LocalDateTime.now().minusDays(1);
        Necesidad vieja = new Necesidad("v", "N-V", "Vieja", "x", "u", 1, 0, "Recurrente", "", "MENSUAL", "info", ayer.minusDays(5));
        Necesidad nueva = new Necesidad("n", "N-N", "Nueva", "x", "u", 1, 0, "Recurrente", "", "MENSUAL", "info", ayer);
        Necesidad sinFecha = nec("SinFecha", "x", "Recurrente", 0, 1);
        List<Necesidad> lista = List.of(sinFecha, vieja, nueva);
        assertEquals(List.of("Nueva", "Vieja", "SinFecha"), nombres(new FiltroNecesidades(null, null, null, null).aplicar(lista)));
        assertEquals(List.of("SinFecha", "Vieja", "Nueva"), nombres(new FiltroNecesidades(null, null, null, "antiguas").aplicar(lista)));
    }

    @Test
    void buscaEnDescripcionYSubcategoriaSinTildesNiMayusculas() {
        assertEquals(List.of("Lápices", "Mochilas"), nombres(new FiltroNecesidades("utiles", null, null, null).aplicar(todas)));
        assertEquals(List.of("Lápices"), nombres(new FiltroNecesidades("LAPI", null, null, null).aplicar(todas)));
    }

    @Test
    void filtraPorTipoYEstado() {
        assertEquals(List.of("Leche"), nombres(new FiltroNecesidades(null, "extraordinaria", null, null).aplicar(todas)));
        assertEquals(List.of("Leche"), nombres(new FiltroNecesidades(null, null, "satisfecha", null).aplicar(todas)));
        assertEquals(List.of("Lápices", "Mochilas"), nombres(new FiltroNecesidades(null, null, "activa", null).aplicar(todas)));
    }

    @Test
    void ordenaPorCoberturaYNombre() {
        assertEquals(List.of("Lápices", "Mochilas", "Leche"),
                nombres(new FiltroNecesidades(null, null, null, "menos-cubiertas").aplicar(todas)));
        assertEquals(List.of("Leche", "Mochilas", "Lápices"),
                nombres(new FiltroNecesidades(null, null, null, "mas-cubiertas").aplicar(todas)));
        assertEquals(List.of("Lápices", "Leche", "Mochilas"),
                nombres(new FiltroNecesidades(null, null, null, "nombre").aplicar(List.of(mochilas, leche, lapices))));
        assertTrue(new FiltroNecesidades(null, null, null, "nombre").activo());
    }
}
