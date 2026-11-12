package com.donatrack.autenticacion.usuario.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.donatrack.autenticacion.keycloak.client.KeycloakAdmin;
import com.donatrack.autenticacion.keycloak.client.dto.NuevoUsuario;
import com.donatrack.autenticacion.usuario.dominio.Rol;

/** Crea el usuario en Keycloak y le asigna el rol. Si el rol falla, borra el usuario para no dejarlo a medias. */
@Service
public class GestorUsuarios {

    private static final Logger log = LoggerFactory.getLogger(GestorUsuarios.class);

    private final KeycloakAdmin keycloak;

    public GestorUsuarios(KeycloakAdmin keycloak) {
        this.keycloak = keycloak;
    }

    /** Devuelve el id del usuario en Keycloak. */
    public String crear(NuevoUsuario usuario, Rol rol) {
        String id = keycloak.crearUsuario(usuario);
        try {
            keycloak.asignarRol(id, rol);
        } catch (RuntimeException e) {
            try {
                keycloak.eliminarUsuario(id);
            } catch (RuntimeException alBorrar) {
                log.warn("No se pudo borrar el usuario {} tras fallar la asignación del rol: {}", id, alBorrar.getMessage());
            }
            throw e;
        }
        return id;
    }
}
