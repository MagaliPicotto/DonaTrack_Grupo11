package com.donatrack.autenticacion.tokens.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.donatrack.autenticacion.config.ServiciosProperties;
import com.donatrack.autenticacion.excepciones.AccesoDenegadoException;
import com.donatrack.autenticacion.excepciones.CredencialesInvalidasException;
import com.donatrack.autenticacion.tokens.dto.AutorizacionResponse;
import com.donatrack.autenticacion.tokens.dto.ResultadoValidacion;

class AutorizadorTokensTest {

    private final ValidadorTokens validador = mock(ValidadorTokens.class);
    private final AutorizadorTokens autorizador =
        new AutorizadorTokens(new ServiciosProperties("interno"), validador);

    @Test
    void tokenInterno_esServicioSinPreguntarAKeycloak() {
        AutorizacionResponse quien = autorizador.autorizar("interno", List.of("SERVICIO"));

        assertEquals("SERVICIO", quien.rol());
        assertNull(quien.idUsuario());
        verify(validador, never()).validar(anyString());
    }

    @Test
    void usuarioConUnRolPermitido_devuelveQuienEs() {
        when(validador.validar("jwt")).thenReturn(new ResultadoValidacion(true, "u-1", "ana@mail.com", "DONANTE"));

        AutorizacionResponse quien = autorizador.autorizar("jwt", List.of("ADMIN", "DONANTE"));

        assertEquals("u-1", quien.idUsuario());
        assertEquals("DONANTE", quien.rol());
    }

    @Test
    void usuarioSinElRol_403() {
        when(validador.validar("jwt")).thenReturn(new ResultadoValidacion(true, "u-1", "ana@mail.com", "DONANTE"));

        assertThrows(AccesoDenegadoException.class, () -> autorizador.autorizar("jwt", List.of("ADMIN")));
    }

    @Test
    void tokenInactivo_401() {
        when(validador.validar("vencido")).thenReturn(ResultadoValidacion.inactivo());

        assertThrows(CredencialesInvalidasException.class, () -> autorizador.autorizar("vencido", List.of("ADMIN")));
    }

    @Test
    void usuarioSinRol_esRegistroPendiente_ySoloPasaDondeLoAceptan() {
        when(validador.validar("jwt")).thenReturn(new ResultadoValidacion(true, "u-1", "ana@gmail.com", null));

        assertEquals("REGISTRO_PENDIENTE", autorizador.autorizar("jwt", List.of("REGISTRO_PENDIENTE")).rol());
        assertThrows(AccesoDenegadoException.class,
            () -> autorizador.autorizar("jwt", List.of("ADMIN", "DONANTE", "ENTIDAD_BENEFICIARIA", "CHOFER")));
    }

    @Test
    void sinRolesPedidos_soloIdentifica() {
        when(validador.validar("jwt")).thenReturn(new ResultadoValidacion(true, "u-1", "ana@mail.com", "CHOFER"));

        assertEquals("CHOFER", autorizador.autorizar("jwt", List.of()).rol());
    }

    @Test
    void servicioNoPuedeEntrarDondeSoloVaAdmin_403() {
        assertThrows(AccesoDenegadoException.class, () -> autorizador.autorizar("interno", List.of("ADMIN")));
    }
}
