package com.donaciones.serviciodonacionesydonantes.persona.models;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;

class PersonaTest {

    @Test
    void conMail_pasa() {
        Persona persona = persona(new Contacto(TipoContacto.MAIL, "ana@mail.com", true));

        assertDoesNotThrow(persona::exigirMail);
    }

    @Test
    void conMailYOtrosContactos_pasa() {
        Persona persona = persona(new Contacto(TipoContacto.WHATSAPP, "+5491155555555", true),
            new Contacto(TipoContacto.MAIL, "ana@mail.com", false));

        assertDoesNotThrow(persona::exigirMail);
    }

    @Test
    void sinContactos_400() {
        assertThrows(SolicitudInvalidaException.class, persona()::exigirMail);
    }

    @Test
    void soloWhatsapp_400() {
        Persona persona = persona(new Contacto(TipoContacto.WHATSAPP, "+5491155555555", true));

        assertThrows(SolicitudInvalidaException.class, persona::exigirMail);
    }

    @Test
    void mailEnBlanco_400() {
        Persona persona = persona(new Contacto(TipoContacto.MAIL, "  ", true));

        assertThrows(SolicitudInvalidaException.class, persona::exigirMail);
    }

    private static Persona persona(Contacto... contactos) {
        return new PersonaHumana(new ArrayList<>(List.of(contactos)), null, null, "Ana", "Pérez", null, Genero.FEMENINO);
    }
}
