package com.donaciones.serviciodonacionesydonantes.seguridad;

/**
 * Valida un token de usuario. Lo resuelve el servicio de autenticación (POST /api/tokens/validacion). Si no se puede
 * validar (autenticación o Keycloak caídos) lanza una excepción.
 */
@FunctionalInterface
public interface ValidadorTokensUsuario {

    ResultadoValidacion validar(String token);
}
