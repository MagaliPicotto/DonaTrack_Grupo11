package com.donatrack.autenticacion.usuario.service;

import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.donatrack.autenticacion.excepciones.NoEncontradoException;
import com.donatrack.autenticacion.keycloak.client.KeycloakAdmin;
import com.donatrack.autenticacion.notificaciones.PublicadorNotificaciones;
import com.donatrack.autenticacion.usuario.dominio.Usuario;
import com.donatrack.autenticacion.usuario.dto.AltaUsuarioLote;
import com.donatrack.autenticacion.usuario.dto.ResultadoAltaLote;

/** Operaciones sobre usuarios que pide el servicio de donaciones cuando cambian sus personas. */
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
        return personas.stream().map(this::darUsuario).toList();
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
            log.warn("No se pudo dar usuario a la persona {}: {}", persona.idPersona(), e.getMessage());
            return error(persona, e.getMessage());
        }
    }

    /** Baja de la persona en donaciones: el usuario queda deshabilitado. Si ya lo estaba, no hace nada. */
    public void deshabilitar(String idUsuario) {
        Usuario usuario = keycloak.buscar(idUsuario)
            .orElseThrow(() -> new NoEncontradoException("No existe el usuario " + idUsuario));
        if (usuario.estaActivo()) {
            keycloak.darDeBaja(idUsuario);
        }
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
