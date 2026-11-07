package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class TipoPeriodoTest {

    private static LocalDate fecha(int anio, int mes, int dia) {
        return LocalDate.of(anio, mes, dia);
    }

    @Test
    void semanal_duraSieteDias() {
        assertEquals(fecha(2026, 9, 7), TipoPeriodo.SEMANAL.calcularFin(fecha(2026, 9, 1)));
    }

    @Test
    void quincenal_del1_terminaEl15() {
        assertEquals(fecha(2026, 9, 15), TipoPeriodo.QUINCENAL.calcularFin(fecha(2026, 9, 1)));
    }

    @Test
    void quincenal_del15_terminaEseDia() {
        assertEquals(fecha(2026, 9, 15), TipoPeriodo.QUINCENAL.calcularFin(fecha(2026, 9, 15)));
    }

    @Test
    void quincenal_del16_terminaFinDeMes() {
        assertEquals(fecha(2026, 9, 30), TipoPeriodo.QUINCENAL.calcularFin(fecha(2026, 9, 16)));
        assertEquals(fecha(2027, 2, 28), TipoPeriodo.QUINCENAL.calcularFin(fecha(2027, 2, 16)));
        assertEquals(fecha(2028, 2, 29), TipoPeriodo.QUINCENAL.calcularFin(fecha(2028, 2, 16)));
    }

    @Test
    void quincenal_aMitad_primerPeriodoCorto() {
        assertEquals(fecha(2026, 9, 15), TipoPeriodo.QUINCENAL.calcularFin(fecha(2026, 9, 10)));
    }

    @Test
    void mensual_terminaElDiaAnterior() {
        assertEquals(fecha(2026, 9, 30), TipoPeriodo.MENSUAL.calcularFin(fecha(2026, 9, 1)));
    }

    @Test
    void mensual_el31_correElDia() {
        // 31/01 + 1 mes = 28/02 -> fin 27/02; el siguiente arranca el 28/02.
        assertEquals(fecha(2026, 2, 27), TipoPeriodo.MENSUAL.calcularFin(fecha(2026, 1, 31)));
    }

    @Test
    void trimestralSemestralAnual_restanUnDia() {
        assertEquals(fecha(2026, 11, 30), TipoPeriodo.TRIMESTRAL.calcularFin(fecha(2026, 9, 1)));
        assertEquals(fecha(2027, 2, 28), TipoPeriodo.SEMESTRAL.calcularFin(fecha(2026, 9, 1)));
        assertEquals(fecha(2027, 8, 31), TipoPeriodo.ANUAL.calcularFin(fecha(2026, 9, 1)));
    }
}
