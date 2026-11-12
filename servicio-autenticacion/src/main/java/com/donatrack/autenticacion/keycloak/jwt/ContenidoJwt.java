package com.donatrack.autenticacion.keycloak.jwt;

import java.util.Base64;
import java.util.Map;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Lee los claims de un JWT <b>sin verificar la firma</b>. Solo se usa sobre tokens que este servicio acaba de recibir
 * de Keycloak por la red interna (o que ya pasaron la introspección), nunca para decidir si un token es válido.
 */
public final class ContenidoJwt {

    private static final ObjectMapper JSON = new ObjectMapper();

    private ContenidoJwt() {
    }

    public static Map<String, Object> claims(String jwt) {
        String[] partes = jwt == null ? new String[0] : jwt.split("\\.");
        if (partes.length < 2) {
            throw new IllegalArgumentException("El token no tiene formato JWT.");
        }
        try {
            byte[] json = Base64.getUrlDecoder().decode(partes[1]);
            return JSON.readValue(json, new TypeReference<Map<String, Object>>() { });
        } catch (Exception e) {
            throw new IllegalArgumentException("No se pudo leer el contenido del token.", e);
        }
    }

    /** Claim {@code sub}: id del usuario en Keycloak. */
    public static String sujeto(String jwt) {
        Object sub = claims(jwt).get("sub");
        return sub == null ? null : sub.toString();
    }
}
