package com.donatrack.autenticacion.chofer.service;

import java.util.Comparator;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.donatrack.autenticacion.chofer.dto.ChoferResponse;
import com.donatrack.autenticacion.chofer.dto.DatosChoferRequest;
import com.donatrack.autenticacion.excepciones.ConflictoException;
import com.donatrack.autenticacion.excepciones.NoEncontradoException;
import com.donatrack.autenticacion.keycloak.client.KeycloakAdmin;
import com.donatrack.autenticacion.notificaciones.PublicadorNotificaciones;
import com.donatrack.autenticacion.usuario.dominio.Rol;
import com.donatrack.autenticacion.usuario.dominio.Usuario;
import com.donatrack.autenticacion.usuario.service.GestorUsuarios;
import com.donatrack.autenticacion.usuario.service.UsuarioCreado;

/** ABML de choferes: usuarios con el rol CHOFER, que pueden operar las rutas de cualquier camión. */
@Service
public class GestorChoferes {

    private static final Logger log = LoggerFactory.getLogger(GestorChoferes.class);

    private final KeycloakAdmin keycloak;
    private final GestorUsuarios gestorUsuarios;
    private final PublicadorNotificaciones notificaciones;

    public GestorChoferes(KeycloakAdmin keycloak, GestorUsuarios gestorUsuarios, PublicadorNotificaciones notificaciones) {
        this.keycloak = keycloak;
        this.gestorUsuarios = gestorUsuarios;
        this.notificaciones = notificaciones;
    }

    public ChoferResponse crear(DatosChoferRequest pedido) {
        UsuarioCreado creado = gestorUsuarios.crearConContrasenaTemporal(
            pedido.email(), pedido.nombre(), pedido.apellido(), Rol.CHOFER);
        notificaciones.enviarBienvenida(creado.email(), creado.contrasenaTemporal());
        log.info("Alta de chofer {}", creado.idUsuario());
        return ChoferResponse.de(chofer(creado.idUsuario()));
    }

    /** Choferes activos, ordenados por apellido y nombre. */
    public List<ChoferResponse> listar() {
        return listar(false);
    }

    /** bajas: false = activos, true = dados de baja. Ordenados por apellido y nombre. */
    public List<ChoferResponse> listar(boolean bajas) {
        return keycloak.listarConRol(Rol.CHOFER).stream()
            .filter(u -> u.estaActivo() != bajas)
            .sorted(Comparator.comparing((Usuario u) -> textoOVacio(u.getApellido()))
                .thenComparing(u -> textoOVacio(u.getNombre())))
            .map(ChoferResponse::de)
            .toList();
    }

    public ChoferResponse obtener(String id) {
        return ChoferResponse.de(chofer(id));
    }

    public ChoferResponse modificar(String id, DatosChoferRequest pedido) {
        if (!chofer(id).estaActivo()) {
            throw new ConflictoException("El chofer " + id + " está dado de baja.");
        }
        keycloak.actualizarDatos(id, pedido.email(), pedido.nombre(), pedido.apellido());
        log.info("Chofer {} modificado", id);
        return ChoferResponse.de(chofer(id));
    }

    /** Deshace la baja: vuelve a habilitar el usuario (entra con su contraseña de siempre). 409 si no estaba de baja. */
    public ChoferResponse reactivar(String id) {
        if (chofer(id).estaActivo()) {
            throw new ConflictoException("El chofer " + id + " no está dado de baja.");
        }
        keycloak.habilitar(id);
        log.info("Chofer {} reactivado", id);
        return ChoferResponse.de(chofer(id));
    }

    public void darDeBaja(String id) {
        if (!chofer(id).estaActivo()) {
            throw new ConflictoException("El chofer " + id + " ya está dado de baja.");
        }
        keycloak.darDeBaja(id);
        log.info("Chofer {} dado de baja", id);
    }

    private Usuario chofer(String id) {
        return keycloak.buscar(id)
            .filter(u -> u.tieneRol(Rol.CHOFER))
            .orElseThrow(() -> new NoEncontradoException("No existe el chofer " + id));
    }

    private static String textoOVacio(String texto) {
        return texto == null ? "" : texto;
    }
}
