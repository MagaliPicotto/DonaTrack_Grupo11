package com.donatrack.autenticacion.tokens.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.donatrack.autenticacion.config.ServiciosProperties;
import com.donatrack.autenticacion.excepciones.AccesoDenegadoException;
import com.donatrack.autenticacion.excepciones.CredencialesInvalidasException;
import com.donatrack.autenticacion.tokens.dto.ResultadoValidacion;
import com.donatrack.autenticacion.tokens.dto.AutorizacionResponse;

/**
 * Decide si quien tiene un token puede usar un endpoint de otro servicio: identifica al dueño del token y compara su
 * rol con los que exige el endpoint. Así los demás servicios no deciden permisos, solo declaran qué roles pide cada
 * endpoint.
 */
@Service
public class AutorizadorTokens {

    private static final Logger log = LoggerFactory.getLogger(AutorizadorTokens.class);

    private static final String SERVICIO = "SERVICIO";
    /** Usuario sin rol de DonaTrack: entró con Google y todavía no completó su registro. */
    static final String REGISTRO_PENDIENTE = "REGISTRO_PENDIENTE";

    private final byte[] tokenInterno;
    private final ValidadorTokens validadorTokens;

    public AutorizadorTokens(ServiciosProperties servicios, ValidadorTokens validadorTokens) {
        this.tokenInterno = servicios.tokenInterno().getBytes(StandardCharsets.UTF_8);
        this.validadorTokens = validadorTokens;
    }

    /**
     * Quién es el dueño del token, si tiene alguno de los roles pedidos (lista vacía: no se chequea el rol).
     * CredencialesInvalidasException (401) si el token no es válido; AccesoDenegadoException (403) si no tiene el rol.
     */
    public AutorizacionResponse autorizar(String token, List<String> roles) {
        AutorizacionResponse quien = identificar(token);
        if (roles != null && !roles.isEmpty() && !roles.contains(quien.rol())) {
            log.warn("Acceso denegado: usuario {} con rol {} no tiene ninguno de los roles {}", quien.idUsuario(), quien.rol(), roles);
            throw new AccesoDenegadoException("No tenés permiso para realizar esta operación.");
        }
        return quien;
    }

    private AutorizacionResponse identificar(String token) {
        if (esTokenInterno(token)) {
            return new AutorizacionResponse(null, null, SERVICIO);
        }
        ResultadoValidacion resultado = validadorTokens.validar(token);
        if (!resultado.activo()) {
            log.warn("Token inválido, vencido o de una sesión cerrada");
            throw new CredencialesInvalidasException("El token es inválido, venció o la sesión fue cerrada.");
        }
        String rol = resultado.rol() == null ? REGISTRO_PENDIENTE : resultado.rol();
        return new AutorizacionResponse(resultado.idUsuario(), resultado.email(), rol);
    }

    /** Comparación en tiempo constante, para no dar pistas del token interno por el tiempo de respuesta. */
    private boolean esTokenInterno(String token) {
        return MessageDigest.isEqual(tokenInterno, token.getBytes(StandardCharsets.UTF_8));
    }
}
