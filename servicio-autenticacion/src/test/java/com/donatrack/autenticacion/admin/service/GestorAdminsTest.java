package com.donatrack.autenticacion.admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.donatrack.autenticacion.admin.dto.AdminResponse;
import com.donatrack.autenticacion.admin.dto.AltaAdminRequest;
import com.donatrack.autenticacion.admin.dto.ModificarAdminRequest;
import com.donatrack.autenticacion.excepciones.ConflictoException;
import com.donatrack.autenticacion.excepciones.NoEncontradoException;
import com.donatrack.autenticacion.excepciones.ServicioExternoException;
import com.donatrack.autenticacion.keycloak.client.KeycloakAdmin;
import com.donatrack.autenticacion.usuario.dominio.Usuario;
import com.donatrack.autenticacion.usuario.dominio.Rol;
import com.donatrack.autenticacion.usuario.service.GestorUsuarios;

class GestorAdminsTest {

    private static final LocalDate HOY = LocalDate.now();

    private KeycloakAdmin keycloak;
    private GestorAdmins gestor;
    private com.donatrack.autenticacion.notificaciones.PublicadorNotificaciones notificaciones;

    @BeforeEach
    void preparar() {
        keycloak = mock(KeycloakAdmin.class);
        notificaciones = mock(com.donatrack.autenticacion.notificaciones.PublicadorNotificaciones.class);
        gestor = new GestorAdmins(keycloak, new GestorUsuarios(keycloak), notificaciones);
    }

    @Test
    void crear_creaElUsuarioConRolAdmin() {
        when(keycloak.crearUsuario(any())).thenReturn("id-1");
        esAdmin(activo("id-1", "carla@donatrack.com", "Carla", "Méndez"));

        AdminResponse creado = gestor.crear(new AltaAdminRequest("carla@donatrack.com", "UnaClave123", "Carla", "Méndez"));

        verify(keycloak).asignarRol("id-1", Rol.ADMIN);
        assertEquals("carla@donatrack.com", creado.email());
    }

    @Test
    void crear_siFallaElRol_borraElUsuario() {
        when(keycloak.crearUsuario(any())).thenReturn("id-1");
        doThrow(new ServicioExternoException("caído", null)).when(keycloak).asignarRol("id-1", Rol.ADMIN);

        assertThrows(ServicioExternoException.class,
            () -> gestor.crear(new AltaAdminRequest("carla@donatrack.com", "UnaClave123", "Carla", "Méndez")));
        verify(keycloak).eliminarUsuario("id-1");
    }

    @Test
    void listar_soloActivosOrdenadosPorApellido() {
        when(keycloak.listarConRol(Rol.ADMIN)).thenReturn(List.of(
            activo("1", "z@d.com", "Ana", "Zapata"),
            new Usuario("2", "b@d.com", "Beto", "Baja", Rol.ADMIN, false, HOY),
            activo("3", "a@d.com", "Carla", "Alvarez")));

        List<AdminResponse> admins = gestor.listar();

        assertEquals(List.of("3", "1"), admins.stream().map(AdminResponse::id).toList());
    }

    @Test
    void obtener_usuarioQueNoEsAdmin_404() {
        when(keycloak.buscar("id-1")).thenReturn(
            Optional.of(new Usuario("id-1", "d@d.com", "Don", "Ante", Rol.DONANTE, true, HOY)));

        assertThrows(NoEncontradoException.class, () -> gestor.obtener("id-1"));
    }

    @Test
    void obtener_inexistente_404() {
        when(keycloak.buscar("nada")).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class, () -> gestor.obtener("nada"));
    }

    @Test
    void modificar_actualizaLosDatos() {
        esAdmin(activo("id-1", "carla@donatrack.com", "Carla", "Méndez"));

        gestor.modificar("id-1", new ModificarAdminRequest("carla.m@donatrack.com", "Carla", "Méndez"));

        verify(keycloak).actualizarDatos("id-1", "carla.m@donatrack.com", "Carla", "Méndez");
    }

    @Test
    void modificar_dadoDeBaja_conflicto() {
        esAdmin(new Usuario("id-1", "c@d.com", "Carla", "Méndez", Rol.ADMIN, false, HOY));

        assertThrows(ConflictoException.class,
            () -> gestor.modificar("id-1", new ModificarAdminRequest("c@d.com", "Carla", "Méndez")));
        verify(keycloak, never()).actualizarDatos(any(), any(), any(), any());
    }

    @Test
    void darDeBaja_deshabilitaElUsuario() {
        esAdmin(activo("id-1", "c@d.com", "Carla", "Méndez"));
        when(keycloak.listarConRol(Rol.ADMIN)).thenReturn(List.of(
            activo("id-1", "c@d.com", "Carla", "Méndez"), activo("id-2", "a@d.com", "Ana", "Alvarez")));

        gestor.darDeBaja("id-1");

        verify(keycloak).darDeBaja("id-1");
    }

    @Test
    void darDeBaja_ultimoAdminActivo_conflicto() {
        esAdmin(activo("id-1", "c@d.com", "Carla", "Méndez"));
        when(keycloak.listarConRol(Rol.ADMIN)).thenReturn(List.of(activo("id-1", "c@d.com", "Carla", "Méndez")));

        assertThrows(ConflictoException.class, () -> gestor.darDeBaja("id-1"));
        verify(keycloak, never()).darDeBaja(any());
    }

    @Test
    void darDeBaja_yaDadoDeBaja_conflicto() {
        esAdmin(new Usuario("id-1", "c@d.com", "Carla", "Méndez", Rol.ADMIN, false, HOY));

        assertThrows(ConflictoException.class, () -> gestor.darDeBaja("id-1"));
    }

    @Test
    void crearSinContrasena_generaUnaTemporalYMandaLaBienvenida() {
        when(keycloak.crearUsuario(any())).thenReturn("id-1");
        esAdmin(activo("id-1", "carla@donatrack.com", "Carla", "Méndez"));

        gestor.crear(new AltaAdminRequest("carla@donatrack.com", null, "Carla", "Méndez"));

        // La contraseña es temporal (la tiene que cambiar al entrar) y le llega por mail.
        org.mockito.ArgumentCaptor<com.donatrack.autenticacion.keycloak.client.dto.NuevoUsuario> nuevo =
            org.mockito.ArgumentCaptor.forClass(com.donatrack.autenticacion.keycloak.client.dto.NuevoUsuario.class);
        verify(keycloak).crearUsuario(nuevo.capture());
        verify(keycloak).asignarRol("id-1", Rol.ADMIN);
        verify(notificaciones).enviarBienvenida(org.mockito.ArgumentMatchers.eq("carla@donatrack.com"),
            org.mockito.ArgumentMatchers.argThat(c -> c != null && c.length() >= 8));
    }

    @Test
    void crearConContrasena_laUsaYNoMandaMail() {
        when(keycloak.crearUsuario(any())).thenReturn("id-1");
        esAdmin(activo("id-1", "carla@donatrack.com", "Carla", "Méndez"));

        gestor.crear(new AltaAdminRequest("carla@donatrack.com", "UnaClave123", "Carla", "Méndez"));

        org.mockito.Mockito.verifyNoInteractions(notificaciones);
    }

    @Test
    void listarBajas_soloLosDadosDeBaja() {
        when(keycloak.listarConRol(Rol.ADMIN)).thenReturn(List.of(
            activo("1", "z@d.com", "Ana", "Zapata"),
            new Usuario("2", "b@d.com", "Beto", "Baja", Rol.ADMIN, false, HOY)));

        assertEquals(List.of("2"), gestor.listar(true).stream().map(AdminResponse::id).toList());
        assertEquals(List.of("1"), gestor.listar(false).stream().map(AdminResponse::id).toList());
    }

    @Test
    void reactivar_dadoDeBajaLoHabilita_yActivo409() {
        esAdmin(new Usuario("2", "b@d.com", "Beto", "Baja", Rol.ADMIN, false, HOY));
        gestor.reactivar("2");
        verify(keycloak).habilitar("2");

        esAdmin(activo("1", "z@d.com", "Ana", "Zapata"));
        assertThrows(ConflictoException.class, () -> gestor.reactivar("1"));
    }

    private void esAdmin(Usuario usuario) {
        when(keycloak.buscar(usuario.getId())).thenReturn(Optional.of(usuario));
    }

    private static Usuario activo(String id, String email, String nombre, String apellido) {
        return new Usuario(id, email, nombre, apellido, Rol.ADMIN, true, HOY);
    }
}
