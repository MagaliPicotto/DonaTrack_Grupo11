package com.donaciones.serviciodonacionesydonantes.persona.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.donante.repositories.DonanteRepository;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.repositories.EntidadBeneficiariaRepository;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.repositories.NecesidadRepository;
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.repositories.PersonaRepository;

@ExtendWith(MockitoExtension.class)
class PersonaActualServiceTest {

    @Mock
    private PersonaRepository personaRepository;
    @Mock
    private DonanteRepository donanteRepository;
    @Mock
    private EntidadBeneficiariaRepository entidadRepository;
    @Mock
    private NecesidadRepository necesidadRepository;
    @InjectMocks
    private PersonaActualService servicio;

    @AfterEach
    void limpiarSesion() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void donanteSinPersonaTieneElRegistroIncompleto() {
        autenticar("sub-ana", "DONANTE");
        when(personaRepository.buscarPorUsuario("sub-ana")).thenReturn(Optional.empty());
        when(donanteRepository.buscarPorUsuario("sub-ana")).thenReturn(Optional.empty());
        when(entidadRepository.buscarPorUsuario("sub-ana")).thenReturn(Optional.empty());

        var actual = servicio.actual();

        assertNull(actual.idPersona());
        assertEquals(List.of("DONANTE"), actual.roles());
        assertFalse(actual.registroCompleto());
        assertEquals("sub-ana", servicio.idUsuarioAVincular().orElseThrow());
    }

    @Test
    void donanteConPersonaDevuelveSusIds() {
        UUID id = UUID.randomUUID();
        autenticar("sub-ana", "DONANTE");
        Persona persona = org.mockito.Mockito.mock(PersonaHumana.class);
        Donante donante = org.mockito.Mockito.mock(Donante.class);
        when(persona.getId()).thenReturn(id);
        when(donante.getId()).thenReturn(id);
        when(personaRepository.buscarPorUsuario("sub-ana")).thenReturn(Optional.of(persona));
        when(donanteRepository.buscarPorUsuario("sub-ana")).thenReturn(Optional.of(donante));
        when(entidadRepository.buscarPorUsuario("sub-ana")).thenReturn(Optional.empty());

        var actual = servicio.actual();

        assertEquals(id, actual.idPersona());
        assertEquals("HUMANA", actual.tipoPersona());
        assertEquals(id, actual.idDonante());
        assertNull(actual.idEntidad());
        assertTrue(actual.registroCompleto());
    }

    @Test
    void adminNoSeVinculaYSuRegistroEstaCompletoAunqueNoTengaPersona() {
        autenticar("sub-admin", "ADMIN");
        when(personaRepository.buscarPorUsuario("sub-admin")).thenReturn(Optional.empty());
        when(donanteRepository.buscarPorUsuario("sub-admin")).thenReturn(Optional.empty());
        when(entidadRepository.buscarPorUsuario("sub-admin")).thenReturn(Optional.empty());

        assertTrue(servicio.actual().registroCompleto());
        assertTrue(servicio.idUsuarioAVincular().isEmpty());
    }

    @Test
    void esElDonanteSoloCuandoElIdCoincide() {
        UUID id = UUID.randomUUID();
        autenticar("sub-ana", "DONANTE");
        Donante donante = org.mockito.Mockito.mock(Donante.class);
        when(donante.getId()).thenReturn(id);
        when(donanteRepository.buscarPorUsuario("sub-ana")).thenReturn(Optional.of(donante));

        assertTrue(servicio.esElDonante(SecurityContextHolder.getContext().getAuthentication(), id));
        assertFalse(servicio.esElDonante(SecurityContextHolder.getContext().getAuthentication(), UUID.randomUUID()));
    }

    @Test
    void exigirSinPersonaFallaSiYaTieneUna() {
        when(personaRepository.buscarPorUsuario("sub-ana")).thenReturn(Optional.of(org.mockito.Mockito.mock(Persona.class)));

        assertThrows(ConflictoException.class, () -> servicio.exigirSinPersona("sub-ana"));
    }

    @Test
    void esLaEntidadSoloCuandoElIdCoincide() {
        UUID id = UUID.randomUUID();
        autenticar("sub-entidad", "ENTIDAD_BENEFICIARIA");
        EntidadBeneficiaria entidad = org.mockito.Mockito.mock(EntidadBeneficiaria.class);
        when(entidad.getId()).thenReturn(id);
        when(entidadRepository.buscarPorUsuario("sub-entidad")).thenReturn(Optional.of(entidad));

        assertTrue(servicio.esLaEntidad(SecurityContextHolder.getContext().getAuthentication(), id));
        assertFalse(servicio.esLaEntidad(SecurityContextHolder.getContext().getAuthentication(), UUID.randomUUID()));
    }

    @Test
    void esLaEntidadDeLaNecesidadSoloCuandoLaNecesidadEsDeEsaEntidad() {
        UUID idEntidad = UUID.randomUUID();
        UUID idNecesidad = UUID.randomUUID();
        autenticar("sub-entidad", "ENTIDAD_BENEFICIARIA");
        EntidadBeneficiaria entidad = org.mockito.Mockito.mock(EntidadBeneficiaria.class);
        Necesidad necesidad = org.mockito.Mockito.mock(Necesidad.class);
        when(entidad.getId()).thenReturn(idEntidad);
        when(necesidad.entidadBeneficiaria()).thenReturn(entidad);
        when(entidadRepository.buscarPorUsuario("sub-entidad")).thenReturn(Optional.of(entidad));
        when(necesidadRepository.buscarPorId(any())).thenReturn(Optional.empty());
        when(necesidadRepository.buscarPorId(idNecesidad)).thenReturn(Optional.of(necesidad));

        var autenticacion = SecurityContextHolder.getContext().getAuthentication();
        assertTrue(servicio.esLaEntidadDeLaNecesidad(autenticacion, idNecesidad));
        assertFalse(servicio.esLaEntidadDeLaNecesidad(autenticacion, UUID.randomUUID()));
    }

    private static void autenticar(String subject, String rol) {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject(subject).claim("scope", "openid").build();
        SecurityContextHolder.getContext().setAuthentication(
            new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
    }
}
