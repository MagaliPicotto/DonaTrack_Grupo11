package com.donatrack.autenticacion.chofer.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.donatrack.autenticacion.chofer.dto.ChoferResponse;
import com.donatrack.autenticacion.excepciones.ConflictoException;
import com.donatrack.autenticacion.keycloak.client.KeycloakAdmin;
import com.donatrack.autenticacion.notificaciones.PublicadorNotificaciones;
import com.donatrack.autenticacion.usuario.dominio.Rol;
import com.donatrack.autenticacion.usuario.dominio.Usuario;
import com.donatrack.autenticacion.usuario.service.GestorUsuarios;

/** Choferes dados de baja: listarlos y reactivarlos. */
class GestorChoferesTest {

    private static final LocalDate HOY = LocalDate.now();

    private KeycloakAdmin keycloak;
    private GestorChoferes gestor;

    @BeforeEach
    void preparar() {
        keycloak = mock(KeycloakAdmin.class);
        gestor = new GestorChoferes(keycloak, new GestorUsuarios(keycloak), mock(PublicadorNotificaciones.class));
    }

    private static Usuario chofer(String id, String apellido, boolean activo) {
        return new Usuario(id, id + "@d.com", "Nombre", apellido, Rol.CHOFER, activo, HOY);
    }

    @Test
    void listarActivosOBajas() {
        when(keycloak.listarConRol(Rol.CHOFER)).thenReturn(List.of(
            chofer("1", "Zapata", true), chofer("2", "Baja", false), chofer("3", "Alvarez", true)));

        assertEquals(List.of("3", "1"), gestor.listar(false).stream().map(ChoferResponse::id).toList());
        assertEquals(List.of("2"), gestor.listar(true).stream().map(ChoferResponse::id).toList());
        assertEquals(gestor.listar(false), gestor.listar());
    }

    @Test
    void reactivar_dadoDeBajaLoHabilita_yActivo409() {
        when(keycloak.buscar("2")).thenReturn(Optional.of(chofer("2", "Baja", false)));
        gestor.reactivar("2");
        verify(keycloak).habilitar("2");

        when(keycloak.buscar("1")).thenReturn(Optional.of(chofer("1", "Zapata", true)));
        assertThrows(ConflictoException.class, () -> gestor.reactivar("1"));
    }
}
