package com.donatrack.autenticacion.seguridad;

/**
 * Valida un token de usuario. En este servicio lo resuelve la introspección en Keycloak; el resto de los servicios
 * le preguntan a este (POST /api/tokens/validacion). Si no se puede validar (Keycloak caído) lanza una excepción.
 */
@FunctionalInterface
public interface ValidadorTokensUsuario {

    ResultadoValidacion validar(String token);
}
