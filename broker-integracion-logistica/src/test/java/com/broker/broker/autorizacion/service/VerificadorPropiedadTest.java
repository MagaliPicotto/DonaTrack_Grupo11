package com.broker.broker.autorizacion.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.broker.broker.autorizacion.client.ClienteDonaciones;
import com.broker.broker.autorizacion.dto.ParticipantesDonacion;
import com.broker.broker.autorizacion.dto.PersonaDeUsuario;
import com.broker.broker.autorizacion.models.Rol;
import com.broker.broker.autorizacion.models.UsuarioLogueado;
import com.broker.broker.excepciones.SinPermisoException;

class VerificadorPropiedadTest {

    private final UUID idDonante = UUID.randomUUID();
    private final UUID idDonacionPropia = UUID.randomUUID();
    private final UUID idDonacionAjena = UUID.randomUUID();

    private GestorUsuarioActual gestorUsuarioActual;
    private ClienteDonaciones donaciones;
    private VerificadorPropiedad verificador;

    @BeforeEach
    void setUp() {
        gestorUsuarioActual = mock(GestorUsuarioActual.class);
        donaciones = mock(ClienteDonaciones.class);
        verificador = new VerificadorPropiedad(gestorUsuarioActual, donaciones);

        when(donaciones.personaDe("u-donante")).thenReturn(Optional.of(
            new PersonaDeUsuario(UUID.randomUUID(), "u-donante", "HUMANA", idDonante, null)));
        when(donaciones.participantes(idDonacionPropia)).thenReturn(Optional.of(
            new ParticipantesDonacion(idDonacionPropia, idDonante, UUID.randomUUID())));
        when(donaciones.participantes(idDonacionAjena)).thenReturn(Optional.of(
            new ParticipantesDonacion(idDonacionAjena, UUID.randomUUID(), UUID.randomUUID())));
    }

    @Test
    void adminPasaSinConsultarDonaciones() {
        when(gestorUsuarioActual.obtener()).thenReturn(new UsuarioLogueado("u-admin", "a@mail.com", Rol.ADMIN));

        assertDoesNotThrow(() -> verificador.exigirParticipaDeTodas(List.of(idDonacionAjena)));
        verifyNoInteractions(donaciones);
    }

    @Test
    void participantePasa() {
        when(gestorUsuarioActual.obtener()).thenReturn(new UsuarioLogueado("u-donante", "d@mail.com", Rol.DONANTE));

        assertDoesNotThrow(() -> verificador.exigirParticipaDeTodas(List.of(idDonacionPropia)));
        assertDoesNotThrow(() -> verificador.exigirParticipaDeTodas(idDonacionPropia.toString()));
    }

    @Test
    void noParticipanteDeAlgunaDonacion_403() {
        when(gestorUsuarioActual.obtener()).thenReturn(new UsuarioLogueado("u-donante", "d@mail.com", Rol.DONANTE));

        assertThrows(SinPermisoException.class,
            () -> verificador.exigirParticipaDeTodas(List.of(idDonacionPropia, idDonacionAjena)));
        assertThrows(SinPermisoException.class, () -> verificador.exigirParticipaDeTodas("no-es-un-uuid"));
    }
}
