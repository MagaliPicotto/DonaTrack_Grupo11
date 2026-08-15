package com.donaciones.serviciodonacionesydonantes.donaciones.dominio;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class EstadoDonacionTest {

    private final LocalDate fecha = LocalDate.of(2026, 8, 15);

    @Test
    void asignado_esAsignado_retornaTrue() {
        assertTrue(new Asignado(fecha).esAsignado());
    }

    @Test
    void enDeposito_esAsignado_retornaFalse() {
        assertFalse(new EnDeposito(fecha).esAsignado());
    }

    @Test
    void demasEstados_esAsignado_retornaFalse() {
        assertFalse(new ListoParaEntregar(fecha).esAsignado());
        assertFalse(new EnTraslado(fecha).esAsignado());
        assertFalse(new Entregado(fecha).esAsignado());
        assertFalse(new EntregaFallida(fecha).esAsignado());
        assertFalse(new Vencido(fecha).esAsignado());
    }
}
