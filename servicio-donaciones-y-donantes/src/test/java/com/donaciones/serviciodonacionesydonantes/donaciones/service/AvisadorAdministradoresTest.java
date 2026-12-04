package com.donaciones.serviciodonacionesydonantes.donaciones.service;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.ClienteAutenticacion;
import com.donaciones.serviciodonacionesydonantes.plugins.notificaciones.NotificacionClient;

class AvisadorAdministradoresTest {

    private final UUID donacion = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private ClienteAutenticacion autenticacion;
    private NotificacionClient notificaciones;
    private AvisadorAdministradores avisador;

    @BeforeEach
    void preparar() {
        autenticacion = mock(ClienteAutenticacion.class);
        notificaciones = mock(NotificacionClient.class);
        avisador = new AvisadorAdministradores(autenticacion, notificaciones);
    }

    @Test
    void entregaFallida_mandaUnMailACadaAdminConElMotivo() {
        when(autenticacion.emailsDeAdmins()).thenReturn(List.of("admin@donatrack.com", "otra@donatrack.com"));

        avisador.alFallarEntrega(List.of(donacion), "Nadie respondió");

        verify(notificaciones).enviarMail(eq("admin@donatrack.com"),
            argThat(m -> m.contains(donacion.toString()) && m.contains("Motivo: Nadie respondió")));
        verify(notificaciones).enviarMail(eq("otra@donatrack.com"), anyString());
    }

    @Test
    void siFallaElMailDeUnAdmin_igualAvisaAlResto() {
        when(autenticacion.emailsDeAdmins()).thenReturn(List.of("a@donatrack.com", "b@donatrack.com"));
        doThrow(new RuntimeException("cola caída")).when(notificaciones).enviarMail(eq("a@donatrack.com"), anyString());

        avisador.alFallarEntrega(List.of(donacion), "Dirección incorrecta");

        verify(notificaciones).enviarMail(eq("b@donatrack.com"), anyString());
    }

    @Test
    void sinDonaciones_noAvisaANadie() {
        avisador.alFallarEntrega(List.of(), "x");

        verifyNoInteractions(autenticacion);
        verify(notificaciones, never()).enviarMail(anyString(), anyString());
    }
}
