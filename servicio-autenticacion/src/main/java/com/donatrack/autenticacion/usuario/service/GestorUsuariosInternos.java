package com.donatrack.autenticacion.usuario.service;

import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.donatrack.autenticacion.excepciones.ConflictoException;
import com.donatrack.autenticacion.excepciones.NoEncontradoException;
import com.donatrack.autenticacion.keycloak.client.KeycloakAdmin;
import com.donatrack.autenticacion.keycloak.client.dto.NuevoUsuario;
import com.donatrack.autenticacion.notificaciones.PublicadorNotificaciones;
import com.donatrack.autenticacion.usuario.dominio.Usuario;
import com.donatrack.autenticacion.usuario.dto.AltaUsuarioLote;
import com.donatrack.autenticacion.usuario.dto.AltaUsuarioRequest;
import com.donatrack.autenticacion.usuario.dto.AltaUsuarioResponse;
import com.donatrack.autenticacion.usuario.dto.ResultadoAltaLote;

/**
 * Operaciones sobre usuarios que pide el servicio de donaciones: el alta (registro, alta por admin, importación CSV),
 * y mantenerlos al día cuando cambian sus personas.
 */
@Service
public class GestorUsuariosInternos {

    private static final Logger log = LoggerFactory.getLogger(GestorUsuariosInternos.class);

    private final KeycloakAdmin keycloak;
    private final GestorUsuarios gestorUsuarios;
    private final PublicadorNotificaciones notificaciones;

    public GestorUsuariosInternos(KeycloakAdmin keycloak, GestorUsuarios gestorUsuarios,
            PublicadorNotificaciones notificaciones) {
        this.keycloak = keycloak;
        this.gestorUsuarios = gestorUsuarios;
        this.notificaciones = notificaciones;
    }

    /**
     * Da usuario a cada persona (importación CSV, R20). Es idempotente por email: si el usuario ya existe con el mismo
     * rol devuelve su id sin crear otro ni mandar mail, así donaciones puede reintentar un lote sin duplicar. Una
     * persona que falla no corta el resto del lote.
     */
    public List<ResultadoAltaLote> darUsuarios(List<AltaUsuarioLote> personas) {
        List<ResultadoAltaLote> resultados = personas.stream().map(this::darUsuario).toList();
        long creados = resultados.stream().filter(ResultadoAltaLote::creado).count();
        long conError = resultados.stream().filter(r -> r.error() != null).count();
        log.info("Alta de usuarios en lote: {} personas, {} creados, {} con error", personas.size(), creados, conError);
        return resultados;
    }

    private ResultadoAltaLote darUsuario(AltaUsuarioLote persona) {
        try {
            if (!persona.rol().permiteRegistro()) {
                return error(persona, "Solo se dan usuarios DONANTE o ENTIDAD_BENEFICIARIA por esta vía.");
            }
            Optional<Usuario> existente = keycloak.buscarPorEmail(persona.email());
            if (existente.isPresent()) {
                if (!existente.get().tieneRol(persona.rol())) {
                    return error(persona, "El email ya tiene un usuario con otro rol.");
                }
                return new ResultadoAltaLote(persona.idPersona(), existente.get().getId(), false, null);
            }
            UsuarioCreado creado = gestorUsuarios.crearConContrasenaTemporal(
                persona.email(), persona.nombre(), persona.apellido(), persona.rol());
            notificaciones.enviarBienvenida(creado.email(), creado.contrasenaTemporal());
            return new ResultadoAltaLote(persona.idPersona(), creado.idUsuario(), true, null);
        } catch (RuntimeException e) {
            log.warn("No se pudo dar usuario a la persona {}: {}", persona.idPersona(), e.getClass().getSimpleName());
            return error(persona, e.getMessage());
        }
    }

    /**
     * Usuario para una persona que acaba de dar de alta donaciones (registro o alta por una persona administradora).
     * Con contraseña: la eligió la persona. Sin ella: se genera una temporal y se le manda por mail. 409 si el email ya
     * tiene usuario.
     */
    public AltaUsuarioResponse crear(AltaUsuarioRequest pedido) {
        if (!pedido.rol().permiteRegistro()) {
            throw new IllegalArgumentException("Solo se crean usuarios DONANTE o ENTIDAD_BENEFICIARIA por esta vía.");
        }
        if (keycloak.buscarPorEmail(pedido.email()).isPresent()) {
            throw new ConflictoException("Ya existe un usuario con el email " + pedido.email());
        }
        String nombre = pedido.nombre() == null ? "" : pedido.nombre();
        String apellido = pedido.apellido() == null ? "" : pedido.apellido();
        if (pedido.contrasena() != null && !pedido.contrasena().isBlank()) {
            String idUsuario = gestorUsuarios.crear(
                new NuevoUsuario(pedido.email(), nombre, apellido, pedido.contrasena()), pedido.rol());
            log.info("Usuario {} creado con rol {}", idUsuario, pedido.rol());
            return new AltaUsuarioResponse(idUsuario);
        }
        UsuarioCreado creado = gestorUsuarios.crearConContrasenaTemporal(pedido.email(), nombre, apellido, pedido.rol());
        notificaciones.enviarBienvenida(creado.email(), creado.contrasenaTemporal());
        log.info("Usuario {} creado con rol {} y contraseña temporal", creado.idUsuario(), pedido.rol());
        return new AltaUsuarioResponse(creado.idUsuario());
    }

    /** Deshace un alta que quedó a medias en donaciones. Si el usuario no existe, no hace nada. */
    public void eliminar(String idUsuario) {
        gestorUsuarios.eliminarSinFallar(idUsuario);
    }

    /** Baja de la persona en donaciones: el usuario queda deshabilitado. Si ya lo estaba, no hace nada. */
    public void deshabilitar(String idUsuario) {
        Usuario usuario = keycloak.buscar(idUsuario)
            .orElseThrow(() -> new NoEncontradoException("No existe el usuario " + idUsuario));
        if (usuario.estaActivo()) {
            keycloak.darDeBaja(idUsuario);
            log.info("Usuario {} deshabilitado por baja de su persona", idUsuario);
        }
    }

    /** La persona dada de baja se reactivó: su usuario vuelve a poder iniciar sesión. 404 si no existe. */
    public void habilitar(String idUsuario) {
        Usuario usuario = keycloak.buscar(idUsuario)
            .orElseThrow(() -> new NoEncontradoException("No existe el usuario " + idUsuario));
        if (!usuario.estaActivo()) {
            keycloak.habilitar(idUsuario);
            log.info("Usuario {} habilitado por reactivación de su persona", idUsuario);
        }
    }

    /**
     * Rol de un usuario que entró con Google y acaba de completar su registro en donaciones. Solo DONANTE o
     * ENTIDAD_BENEFICIARIA (400 si no), y solo si todavía no tiene rol: si ya tiene ese mismo no hace nada (donaciones
     * puede reintentar), y si tiene otro → 409.
     */
    public void asignarRolDeRegistro(String idUsuario, com.donatrack.autenticacion.usuario.dominio.Rol rol) {
        if (!rol.permiteRegistro()) {
            throw new IllegalArgumentException("Al completar el registro solo se puede ser DONANTE o ENTIDAD_BENEFICIARIA.");
        }
        Usuario usuario = keycloak.buscar(idUsuario)
            .orElseThrow(() -> new NoEncontradoException("No existe el usuario " + idUsuario));
        if (usuario.getRol() == rol) {
            return;
        }
        if (usuario.getRol() != null) {
            throw new ConflictoException("El usuario ya tiene el rol " + usuario.getRol() + ".");
        }
        keycloak.asignarRol(idUsuario, rol);
        log.info("Rol {} asignado al usuario {} al completar el registro", rol, idUsuario);
    }

    /** La persona cambió su contacto MAIL: pasa a ser su email de ingreso. ConflictoException si ya lo usa otro. */
    public void cambiarEmail(String idUsuario, String email) {
        keycloak.buscar(idUsuario).orElseThrow(() -> new NoEncontradoException("No existe el usuario " + idUsuario));
        keycloak.actualizarEmail(idUsuario, email);
    }

    private static ResultadoAltaLote error(AltaUsuarioLote persona, String motivo) {
        return new ResultadoAltaLote(persona.idPersona(), null, false, motivo);
    }
}
