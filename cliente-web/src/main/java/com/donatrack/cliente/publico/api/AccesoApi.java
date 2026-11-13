package com.donatrack.cliente.publico.api;

import java.util.Optional;

import com.donatrack.cliente.publico.api.dto.UsuarioDemo;

/** Autenticación. El mock acepta los usuarios de demostración; se reemplaza por Keycloak (OAuth2). */
public interface AccesoApi {

    Optional<UsuarioDemo> autenticar(String email, String contrasena);

    void solicitarRecuperacion(String email);

}
