package com.donatrack.autenticacion.keycloak.client;

import java.util.List;
import java.util.Optional;

import com.donatrack.autenticacion.keycloak.client.dto.NuevoUsuario;
import com.donatrack.autenticacion.usuario.dominio.Rol;
import com.donatrack.autenticacion.usuario.dominio.Usuario;

/**
 * Operaciones sobre los usuarios del realm, por la API de administración de Keycloak. Keycloak es quien guarda los
 * usuarios (en su schema de nuestro Postgres): este servicio nunca lee sus tablas, siempre pasa por la API, y
 * traduce lo que recibe al dominio ({@link Usuario}).
 */
public interface KeycloakAdmin {

    /** Crea el usuario y devuelve su id. ConflictoException si el email ya está registrado. */
    String crearUsuario(NuevoUsuario usuario);

    void asignarRol(String idUsuario, Rol rol);

    /** Borra el usuario (solo para deshacer un alta que quedó a medias). */
    void eliminarUsuario(String idUsuario);

    /** Usuarios que tienen el rol (activos y dados de baja). */
    List<Usuario> listarConRol(Rol rol);

    /** Usuario con su rol de DonaTrack, o vacío si no existe. */
    Optional<Usuario> buscar(String idUsuario);

    /** Cambia email (y username, que es el mismo), nombre y apellido. ConflictoException si el email ya lo usa otro. */
    void actualizarDatos(String idUsuario, String email, String nombre, String apellido);

    /** Baja lógica: deshabilita el usuario (enabled = false), que ya no puede iniciar sesión. */
    void darDeBaja(String idUsuario);
}
