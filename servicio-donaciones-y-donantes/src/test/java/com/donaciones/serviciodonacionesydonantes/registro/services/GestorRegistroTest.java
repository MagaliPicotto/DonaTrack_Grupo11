package com.donaciones.serviciodonacionesydonantes.registro.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import com.donaciones.serviciodonacionesydonantes.donante.dto.ContactoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DocumentoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaHumanaRequestDTO;
import com.donaciones.serviciodonacionesydonantes.donante.services.DonanteService;
import com.donaciones.serviciodonacionesydonantes.entidad.dto.EntidadBeneficiariaDto;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.persona.models.Genero;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoJuridico;
import com.donaciones.serviciodonacionesydonantes.persona.dto.PersonaUsuarioResponse;
import com.donaciones.serviciodonacionesydonantes.persona.services.GestorPersonas;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.ClienteAutenticacion;

class GestorRegistroTest {

    private final ClienteAutenticacion autenticacion = mock(ClienteAutenticacion.class);
    private final DonanteService donanteService = mock(DonanteService.class);
    private final GestorEntidadesBeneficiarias gestorEntidades = mock(GestorEntidadesBeneficiarias.class);
    private final GestorPersonas gestorPersonas = mock(GestorPersonas.class);
    private final GestorRegistro registro =
        new GestorRegistro(autenticacion, donanteService, gestorEntidades, gestorPersonas);

    @Test
    void donante_creaElUsuarioConSuContrasenaYDespuesElDonante() {
        UUID id = UUID.randomUUID();
        CrearDonanteDTO datos = donante("ana@mail.com");
        when(autenticacion.crearUsuario("ana@mail.com", "Ana", "Perez", Rol.DONANTE, "UnaClave123")).thenReturn("u-1");
        when(donanteService.crear(datos, "u-1")).thenReturn(id);

        assertEquals(id, registro.registrarDonante(datos, "UnaClave123"));
    }

    @Test
    void donante_porElAdmin_pideContrasenaTemporal() {
        CrearDonanteDTO datos = donante("ana@mail.com");
        when(autenticacion.crearUsuario("ana@mail.com", "Ana", "Perez", Rol.DONANTE, null)).thenReturn("u-1");
        when(donanteService.crear(datos, "u-1")).thenReturn(UUID.randomUUID());

        registro.registrarDonante(datos, null);

        verify(autenticacion).crearUsuario("ana@mail.com", "Ana", "Perez", Rol.DONANTE, null);
    }

    @Test
    void donante_emailYaRegistrado_409SinCrearUsuario() {
        when(gestorPersonas.existeConEmail("ana@mail.com")).thenReturn(true);

        assertThrows(ConflictoException.class, () -> registro.registrarDonante(donante("ana@mail.com"), "UnaClave123"));
        verify(autenticacion, never()).crearUsuario(anyString(), any(), any(), any(), any());
    }

    @Test
    void donante_documentoYaRegistrado_409SinCrearUsuario() {
        CrearDonanteDTO datos = donante("ana@mail.com");
        when(donanteService.existeDocumento(datos)).thenReturn(true);

        assertThrows(ConflictoException.class, () -> registro.registrarDonante(datos, "UnaClave123"));
        verify(autenticacion, never()).crearUsuario(anyString(), any(), any(), any(), any());
    }

    @Test
    void donante_sinMail_400() {
        assertThrows(SolicitudInvalidaException.class, () -> registro.registrarDonante(donante(null), "UnaClave123"));
        verify(autenticacion, never()).crearUsuario(anyString(), any(), any(), any(), any());
    }

    @Test
    void donante_siFallaElAlta_borraElUsuario() {
        CrearDonanteDTO datos = donante("ana@mail.com");
        when(autenticacion.crearUsuario(anyString(), any(), any(), any(), any())).thenReturn("u-1");
        when(donanteService.crear(datos, "u-1")).thenThrow(new SolicitudInvalidaException("ciudad fuera del catálogo"));

        assertThrows(SolicitudInvalidaException.class, () -> registro.registrarDonante(datos, "UnaClave123"));
        verify(autenticacion).eliminarUsuarioSinFallar("u-1");
    }

    @Test
    void entidad_creaElUsuarioYLeVinculaLaEntidad() {
        EntidadBeneficiariaDto datos = entidad("comedor@mail.com");
        PersonaJuridica persona = mock(PersonaJuridica.class);
        EntidadBeneficiaria armada = new EntidadBeneficiaria(persona, null);
        when(gestorEntidades.desde(datos)).thenReturn(armada);
        when(autenticacion.crearUsuario("comedor@mail.com", "Comedor Norte", null, Rol.ENTIDAD_BENEFICIARIA, "UnaClave123"))
            .thenReturn("u-2");
        when(gestorEntidades.crear(armada)).thenReturn(armada);

        assertSame(armada, registro.registrarEntidad(datos, "UnaClave123"));
        verify(persona).setIdUsuario("u-2");
    }

    @Test
    void entidad_cuitYaRegistrado_409SinCrearUsuario() {
        when(gestorEntidades.existeCuit("30111111111")).thenReturn(true);

        assertThrows(ConflictoException.class, () -> registro.registrarEntidad(entidad("comedor@mail.com"), "UnaClave123"));
        verify(autenticacion, never()).crearUsuario(anyString(), any(), any(), any(), any());
    }

    // ------------------------------------------------------------ completar el registro (entró con Google)

    @Test
    void completarDonante_usaElUsuarioDeGoogleSinCrearOtroYLeDaElRol() {
        UUID id = UUID.randomUUID();
        CrearDonanteDTO datos = donante("ana@gmail.com");
        when(donanteService.crear(datos, "u-g")).thenReturn(id);

        assertEquals(id, registro.completarDonante("u-g", "Ana@Gmail.com", datos));
        verify(autenticacion, never()).crearUsuario(anyString(), any(), any(), any(), any());
        verify(autenticacion).asignarRol("u-g", Rol.DONANTE);
    }

    @Test
    void completarDonante_elMailNoEsElDeLaCuenta_400SinCrearNada() {
        assertThrows(SolicitudInvalidaException.class,
            () -> registro.completarDonante("u-g", "ana@gmail.com", donante("otra@mail.com")));
        verify(donanteService, never()).crear(any(), anyString());
        verify(autenticacion, never()).asignarRol(anyString(), any());
    }

    @Test
    void completarDonante_documentoYaRegistrado_409SinDarElRol() {
        CrearDonanteDTO datos = donante("ana@gmail.com");
        when(donanteService.existeDocumento(datos)).thenReturn(true);

        assertThrows(ConflictoException.class, () -> registro.completarDonante("u-g", "ana@gmail.com", datos));
        verify(autenticacion, never()).asignarRol(anyString(), any());
    }

    @Test
    void completar_reintentoTrasFallarElRol_noCreaOtraPersonaYSoloDaElRol() {
        UUID id = UUID.randomUUID();
        when(gestorPersonas.porUsuario("u-g")).thenReturn(Optional.of(new PersonaUsuarioResponse(id, "u-g", "HUMANA", id, null)));

        assertEquals(id, registro.completarDonante("u-g", "ana@gmail.com", donante("ana@gmail.com")));
        verify(donanteService, never()).crear(any(), anyString());
        verify(autenticacion).asignarRol("u-g", Rol.DONANTE);
    }

    @Test
    void completarEntidad_leVinculaElUsuarioDeGoogleYLeDaElRol() {
        EntidadBeneficiariaDto datos = entidad("comedor@gmail.com");
        PersonaJuridica persona = mock(PersonaJuridica.class);
        EntidadBeneficiaria armada = mock(EntidadBeneficiaria.class);
        UUID id = UUID.randomUUID();
        when(armada.getPersonaJuridica()).thenReturn(persona);
        when(armada.getId()).thenReturn(id);
        when(gestorEntidades.desde(datos)).thenReturn(armada);
        when(gestorEntidades.crear(armada)).thenReturn(armada);

        assertEquals(id, registro.completarEntidad("u-g", "comedor@gmail.com", datos));
        verify(persona).setIdUsuario("u-g");
        verify(autenticacion).asignarRol("u-g", Rol.ENTIDAD_BENEFICIARIA);
        verify(autenticacion, never()).crearUsuario(anyString(), any(), any(), any(), any());
    }

    private static CrearDonanteDTO donante(String email) {
        List<ContactoDto> contactos = email == null
            ? List.of(new ContactoDto("WHATSAPP", "+5491155555555", true))
            : List.of(new ContactoDto("MAIL", email, true));
        return new CrearDonanteDTO("HUMANA",
            new PersonaHumanaRequestDTO("Ana", "Perez", LocalDate.of(1990, 1, 1), Genero.FEMENINO),
            null,
            new PersonaDto(contactos, null, new DocumentoDto("DNI", "40111222")));
    }

    private static EntidadBeneficiariaDto entidad(String email) {
        return new EntidadBeneficiariaDto("Comedor Norte", TipoJuridico.ONG, "Asistencia alimentaria",
            List.of(new ContactoDto("MAIL", email, true)), null, new DocumentoDto("CUIT", "30111111111"));
    }
}
