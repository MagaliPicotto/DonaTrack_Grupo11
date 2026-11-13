package com.donatrack.autenticacion.usuario.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.donatrack.autenticacion.keycloak.client.KeycloakAdmin;
import com.donatrack.autenticacion.keycloak.client.dto.NuevoUsuario;
import com.donatrack.autenticacion.usuario.dominio.Rol;

/** Crea el usuario en Keycloak y le asigna el rol. Si el rol falla, borra el usuario para no dejarlo a medias. */
@Service
public class GestorUsuarios {

    private static final Logger log = LoggerFactory.getLogger(GestorUsuarios.class);

    private final KeycloakAdmin keycloak;
    private final GeneradorContrasenas generadorContrasenas;

    @Autowired
    public GestorUsuarios(KeycloakAdmin keycloak, GeneradorContrasenas generadorContrasenas) {
        this.keycloak = keycloak;
        this.generadorContrasenas = generadorContrasenas;
    }

    public GestorUsuarios(KeycloakAdmin keycloak) {
        this(keycloak, new GeneradorContrasenas());
    }

    /** Usuario con la contraseña que eligió la persona. Devuelve el id del usuario en Keycloak. */
    public String crear(NuevoUsuario usuario, Rol rol) {
        String id = keycloak.crearUsuario(usuario);
        try {
            keycloak.asignarRol(id, rol);
        } catch (RuntimeException e) {
            eliminarSinFallar(id);
            throw e;
        }
        return id;
    }

    /**
     * Usuario con una contraseña temporal generada, marcado para que la cambie en su primer ingreso (alta por admin,
     * importación CSV, choferes). El mail con la contraseña lo manda quien llama, cuando terminó toda la operación.
     */
    public UsuarioCreado crearConContrasenaTemporal(String email, String nombre, String apellido, Rol rol) {
        String contrasena = generadorContrasenas.generar();
        String id = crear(new NuevoUsuario(email, nombre, apellido, contrasena, true), rol);
        return new UsuarioCreado(id, email, contrasena);
    }

    /** Deshace un alta que quedó a medias (por ejemplo, si falló el alta de la persona en donaciones). */
    public void eliminarSinFallar(String idUsuario) {
        try {
            keycloak.eliminarUsuario(idUsuario);
        } catch (RuntimeException e) {
            log.warn("No se pudo borrar el usuario {} al deshacer un alta: {}", idUsuario, e.getMessage());
        }
    }
}
