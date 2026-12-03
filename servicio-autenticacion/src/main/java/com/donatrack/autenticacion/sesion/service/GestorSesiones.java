package com.donatrack.autenticacion.sesion.service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.donatrack.autenticacion.config.RecuperacionProperties;
import com.donatrack.autenticacion.excepciones.AccesoDenegadoException;
import com.donatrack.autenticacion.excepciones.CredencialesInvalidasException;
import com.donatrack.autenticacion.excepciones.NoEncontradoException;
import com.donatrack.autenticacion.keycloak.client.KeycloakAdmin;
import com.donatrack.autenticacion.keycloak.client.KeycloakOidc;
import com.donatrack.autenticacion.keycloak.client.dto.TokensKeycloak;
import com.donatrack.autenticacion.keycloak.jwt.ContenidoJwt;
import com.donatrack.autenticacion.notificaciones.PublicadorNotificaciones;
import com.donatrack.autenticacion.autorizacion.models.UsuarioLogueado;
import com.donatrack.autenticacion.sesion.dto.SesionResponse;
import com.donatrack.autenticacion.usuario.dominio.PedidoRecuperacion;
import com.donatrack.autenticacion.usuario.dominio.Usuario;

/** Sesiones de usuario: login, refresh, logout, datos del usuario logueado y contraseñas. */
@Service
public class GestorSesiones {

    private static final Logger log = LoggerFactory.getLogger(GestorSesiones.class);

    static final String LINK_INVALIDO =
        "El link para restablecer la contraseña es inválido, venció o ya se usó. Pedí uno nuevo.";
    // Los ids de usuario de Keycloak son UUID. Se valida antes de usarlo en la URL de la API de Keycloak.
    private static final Pattern ID_USUARIO = Pattern.compile("[0-9a-fA-F-]{36}");
    private static final int BYTES_SECRETO = 32;

    private final KeycloakOidc oidc;
    private final KeycloakAdmin admin;
    private final PublicadorNotificaciones notificaciones;
    private final RecuperacionProperties recuperacion;
    private final SecureRandom aleatorio = new SecureRandom();

    public GestorSesiones(KeycloakOidc oidc, KeycloakAdmin admin, PublicadorNotificaciones notificaciones,
            RecuperacionProperties recuperacion) {
        this.oidc = oidc;
        this.admin = admin;
        this.notificaciones = notificaciones;
        this.recuperacion = recuperacion;
    }

    public SesionResponse login(String email, String contrasena) {
        TokensKeycloak tokens;
        try {
            tokens = oidc.login(email, contrasena);
        } catch (CredencialesInvalidasException e) {
            log.warn("Login fallido: credenciales inválidas");
            throw e;
        }
        SesionResponse sesion = sesion(tokens);
        log.info("Login exitoso: usuario {} con rol {}", sesion.idUsuario(), sesion.rol());
        return sesion;
    }

    /** Dirección a la que el front manda el navegador para iniciar sesión con Google. */
    public String urlInicioConGoogle(String redirectUri, String state) {
        return oidc.urlInicioConGoogle(redirectUri, state);
    }

    /**
     * Vuelta de Google: cambia el código por los tokens. Si es la primera vez que entra y no tenía cuenta, el usuario
     * no tiene rol (rol null en la respuesta): el front le pide que complete su registro como donante o entidad.
     */
    public SesionResponse loginConGoogle(String codigo, String redirectUri) {
        TokensKeycloak tokens;
        try {
            tokens = oidc.canjearCodigo(codigo, redirectUri);
        } catch (CredencialesInvalidasException e) {
            log.warn("Ingreso con Google fallido: código inválido o vencido");
            throw e;
        }
        SesionResponse sesion = sesion(tokens);
        log.info("Ingreso con Google: usuario {} con rol {} (registro pendiente: {})",
            sesion.idUsuario(), sesion.rol(), sesion.rol() == null);
        return sesion;
    }

    public SesionResponse refrescar(String refreshToken) {
        return sesion(oidc.refrescar(refreshToken));
    }

    /** Cierra la sesión del refresh token, que tiene que ser del mismo usuario que hace el pedido. */
    public void logout(UsuarioLogueado usuario, String refreshToken) {
        String duenio;
        try {
            duenio = ContenidoJwt.sujeto(refreshToken);
        } catch (IllegalArgumentException e) {
            throw new CredencialesInvalidasException("El refresh token es inválido.");
        }
        if (!usuario.getIdUsuario().equals(duenio)) {
            throw new AccesoDenegadoException("El refresh token no corresponde al usuario autenticado.");
        }
        oidc.logout(refreshToken);
        log.info("Logout: usuario {}", usuario.getIdUsuario());
    }

    public Usuario usuario(String idUsuario) {
        return admin.buscar(idUsuario)
            .orElseThrow(() -> new NoEncontradoException("No existe el usuario " + idUsuario));
    }

    /**
     * Cambia la contraseña verificando antes la actual (con un login que se cierra enseguida) y quita la marca de
     * contraseña temporal.
     */
    public void cambiarContrasena(UsuarioLogueado usuario, String actual, String nueva) {
        if (actual.equals(nueva)) {
            throw new IllegalArgumentException("La contraseña nueva tiene que ser distinta de la actual.");
        }
        TokensKeycloak verificacion;
        try {
            verificacion = oidc.login(usuario.getEmail(), actual);
        } catch (CredencialesInvalidasException e) {
            throw new CredencialesInvalidasException("La contraseña actual es incorrecta.");
        }
        cerrarSinFallar(verificacion.refreshToken());
        admin.cambiarContrasena(usuario.getIdUsuario(), nueva);
        admin.marcarCambioDeContrasena(usuario.getIdUsuario(), false);
    }

    /**
     * Olvidé mi contraseña: si el email es de un usuario habilitado, le manda por mail un link para elegir una
     * contraseña nueva, que vence y sirve una sola vez. La contraseña actual no cambia hasta que se usa el link (así
     * nadie puede dejar a otro sin acceso con solo saber su email). Un pedido nuevo invalida el link anterior. No
     * informa si el email existe (para no revelar quién tiene cuenta).
     * <p>
     * El token del link es {@code <idUsuario>.<secreto>}; en Keycloak se guarda solo el hash del secreto.
     */
    public void recuperarContrasena(String email) {
        admin.buscarPorEmail(email)
            .filter(Usuario::estaActivo)
            .ifPresentOrElse(usuario -> {
                String secreto = generarSecreto();
                Instant vencimiento = Instant.now().plus(recuperacion.vigencia());
                admin.guardarPedidoRecuperacion(usuario.getId(), PedidoRecuperacion.para(secreto, vencimiento));
                String link = recuperacion.urlRestablecer() + "?token=" + usuario.getId() + "." + secreto;
                notificaciones.enviarRecuperacion(usuario.getEmail(), link, recuperacion.vigencia());
            }, () -> log.info("Pedido de recuperación para un email sin usuario activo"));
    }

    /**
     * Elige la contraseña nueva con el token del link de recuperación. Borra el pedido (el link no se puede volver a
     * usar) y la marca de contraseña temporal, si la tenía. IllegalArgumentException (400) si el token no es válido,
     * venció o ya se usó.
     */
    public void restablecerContrasena(String token, String nueva) {
        int punto = token.indexOf('.');
        String idUsuario = punto < 0 ? "" : token.substring(0, punto);
        if (!ID_USUARIO.matcher(idUsuario).matches()) {
            throw new IllegalArgumentException(LINK_INVALIDO);
        }
        String secreto = token.substring(punto + 1);
        boolean valido = admin.pedidoRecuperacion(idUsuario)
            .map(pedido -> pedido.acepta(secreto, Instant.now()))
            .orElse(false);
        Usuario usuario = admin.buscar(idUsuario)
            .filter(u -> valido && u.estaActivo())
            .orElseThrow(() -> new IllegalArgumentException(LINK_INVALIDO));
        admin.cambiarContrasena(idUsuario, nueva);
        admin.borrarPedidoRecuperacion(idUsuario);
        if (usuario.debeCambiarContrasena()) {
            admin.marcarCambioDeContrasena(idUsuario, false);
        }
    }

    private String generarSecreto() {
        byte[] bytes = new byte[BYTES_SECRETO];
        aleatorio.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private SesionResponse sesion(TokensKeycloak tokens) {
        String idUsuario = ContenidoJwt.sujeto(tokens.accessToken());
        Usuario usuario = usuario(idUsuario);
        return new SesionResponse(tokens.accessToken(), tokens.refreshToken(), tokens.expiraEn(),
            tokens.refreshExpiraEn(), usuario.getId(), usuario.getEmail(),
            usuario.getRol() == null ? null : usuario.getRol().name(), usuario.debeCambiarContrasena());
    }

    private void cerrarSinFallar(String refreshToken) {
        try {
            oidc.logout(refreshToken);
        } catch (RuntimeException e) {
            log.warn("No se pudo cerrar la sesión de verificación de contraseña: {}", e.getMessage());
        }
    }
}
