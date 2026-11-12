package com.donatrack.incentivos.excepciones;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

class ManejadorExcepcionesTest {

    @Test
    void noEncontradoResponde404() {
        ProblemDetail detalle = new ManejadorExcepciones()
            .noEncontrado(new NoEncontradoException("No existe un perfil incentivo para la persona x"));

        assertEquals(HttpStatus.NOT_FOUND.value(), detalle.getStatus());
        assertEquals("No existe un perfil incentivo para la persona x", detalle.getDetail());
    }
}
