package com.donaciones.serviciodonacionesydonantes.bien.models;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;

class BienCompararConTest {

    @Test
    void compararCon_subcategoriasDistintas_retornaFalse() {
        BienPerecedero arroz = perecedero("Alimentos", LocalDate.of(2026, 12, 31));
        BienPerecedero leche = perecedero("Lacteos", LocalDate.of(2026, 12, 31));

        assertFalse(arroz.compararCon(leche));
    }

    @Test
    void compararCon_mismaSubcategoriaYMismaFecha_retornaTrue() {
        LocalDate vencimiento = LocalDate.of(2026, 12, 31);
        BienPerecedero arroz = perecedero("Alimentos", vencimiento);
        BienPerecedero fideos = perecedero("Alimentos", vencimiento);

        assertTrue(arroz.compararCon(fideos));
    }

    @Test
    void compararCon_mismaSubcategoriaYDistintaFecha_retornaFalse() {
        BienPerecedero arroz = perecedero("Alimentos", LocalDate.of(2026, 12, 31));
        BienPerecedero yogurt = perecedero("Alimentos", LocalDate.of(2026, 9, 1));

        assertFalse(arroz.compararCon(yogurt));
    }

    @Test
    void compararCon_mismaSubcategoriaYMismoUsado_retornaTrue() {
        BienUsable silla = usable("Muebles", true);
        BienUsable mesa = usable("Muebles", true);

        assertTrue(silla.compararCon(mesa));
    }

    @Test
    void compararCon_mismaSubcategoriaYDistintoUsado_retornaFalse() {
        BienUsable sillaUsada = usable("Muebles", true);
        BienUsable sillaNueva = usable("Muebles", false);

        assertFalse(sillaUsada.compararCon(sillaNueva));
    }

    @Test
    void compararCon_mismaSubcategoriaPeroDistintoTipo_retornaFalse() {
        BienPerecedero alimento = perecedero("Alimentos", LocalDate.of(2026, 12, 31));
        BienUsable alimentoUsable = usable("Alimentos", false);

        assertFalse(alimento.compararCon(alimentoUsable));
        assertFalse(alimentoUsable.compararCon(alimento));
    }

    private BienPerecedero perecedero(String nombreSubcategoria, LocalDate fechaVencimiento) {
        return new BienPerecedero(
            subcategoria(nombreSubcategoria),
            "bien",
            1f,
            null,
            fechaVencimiento
        );
    }

    private BienUsable usable(String nombreSubcategoria, Boolean usado) {
        return new BienUsable(
            subcategoria(nombreSubcategoria),
            "bien",
            1f,
            null,
            usado
        );
    }

    private Subcategoria subcategoria(String nombre) {
        return new Subcategoria(nombre, UnidadMedida.UNIDAD);
    }
}
