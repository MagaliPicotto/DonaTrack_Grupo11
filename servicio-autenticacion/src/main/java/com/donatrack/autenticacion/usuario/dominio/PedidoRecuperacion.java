package com.donatrack.autenticacion.usuario.dominio;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

/**
 * "Olvidé mi contraseña" pendiente de un usuario: el hash del secreto que viaja en el link del mail y hasta cuándo
 * vale. Se guarda solo el hash (como atributos del usuario en Keycloak), nunca el secreto: quien lea la base de
 * Keycloak no puede armar un link válido.
 */
public record PedidoRecuperacion(String hashSecreto, Instant vencimiento) {

    public static PedidoRecuperacion para(String secreto, Instant vencimiento) {
        return new PedidoRecuperacion(hash(secreto), vencimiento);
    }

    /** El secreto del link corresponde a este pedido y todavía no venció. */
    public boolean acepta(String secreto, Instant ahora) {
        return secreto != null && ahora.isBefore(vencimiento) && MessageDigest.isEqual(
            hash(secreto).getBytes(StandardCharsets.US_ASCII), hashSecreto.getBytes(StandardCharsets.US_ASCII));
    }

    private static String hash(String secreto) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(secreto.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("La JVM no tiene SHA-256", e);
        }
    }
}
