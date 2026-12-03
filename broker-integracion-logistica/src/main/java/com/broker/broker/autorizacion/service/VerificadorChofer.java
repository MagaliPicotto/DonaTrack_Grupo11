package com.broker.broker.autorizacion.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import com.broker.broker.autorizacion.models.Rol;
import com.broker.broker.autorizacion.models.UsuarioLogueado;
import com.broker.broker.donacion.client.ClienteLogisticaPropia;
import com.broker.broker.excepciones.SinPermisoException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import tools.jackson.databind.ObjectMapper;

/**
 * Chequeos del chofer: solo consulta sus propios camiones y solo opera rutas de camiones en los que está habilitado
 * (la lista de choferes del camión vive en logística). El admin y los servicios pasan siempre.
 */
@Component
public class VerificadorChofer {
    private static final Logger log = LoggerFactory.getLogger(VerificadorChofer.class);

    private static final String SIN_PERMISO = "No estás habilitado para manejar ese camión.";

    private final GestorUsuarioActual gestorUsuarioActual;
    private final ClienteLogisticaPropia logistica;
    private final ObjectMapper json = new ObjectMapper();

    /** Lo único que interesa del camión de logística. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ChoferesDelCamion(java.util.List<String> idsChoferes) {
    }

    public VerificadorChofer(GestorUsuarioActual gestorUsuarioActual, ClienteLogisticaPropia logistica) {
        this.gestorUsuarioActual = gestorUsuarioActual;
        this.logistica = logistica;
    }

    /** Un chofer solo puede consultar sus propios datos: el id pedido tiene que ser el de su token. */
    public void exigirQueSeaElMismo(String idChofer) {
        UsuarioLogueado usuario = gestorUsuarioActual.obtener();
        if (esAdminOServicio(usuario)) {
            return;
        }
        if (usuario == null || usuario.getIdUsuario() == null || !usuario.getIdUsuario().equals(idChofer)) {
            log.warn("Chofer {} rechazado (403): pidió los camiones del chofer {}.",
                    usuario == null ? null : usuario.getIdUsuario(), idChofer);
            throw new SinPermisoException("Solo podés consultar tus propios camiones.");
        }
    }

    /** Un chofer solo opera rutas de camiones en los que está habilitado. */
    public void exigirHabilitado(String patente) {
        UsuarioLogueado usuario = gestorUsuarioActual.obtener();
        if (esAdminOServicio(usuario)) {
            return;
        }
        if (usuario == null || usuario.getIdUsuario() == null) {
            log.warn("Chofer sin id rechazado (403) para el camión {}.", patente);
            throw new SinPermisoException(SIN_PERMISO);
        }
        ResponseEntity<String> camion = logistica.obtenerCamion(patente);
        if (!camion.getStatusCode().is2xxSuccessful() || camion.getBody() == null) {
            log.warn("Chofer {} rechazado (403): no se pudo obtener el camión {} (estado HTTP {}).",
                    usuario.getIdUsuario(), patente, camion.getStatusCode().value());
            throw new SinPermisoException(SIN_PERMISO);
        }
        try {
            ChoferesDelCamion choferes = json.readValue(camion.getBody(), ChoferesDelCamion.class);
            if (choferes.idsChoferes() != null && choferes.idsChoferes().contains(usuario.getIdUsuario())) {
                return;
            }
        } catch (Exception e) {
            // Respuesta ilegible: no se puede saber, se niega.
            log.warn("Respuesta ilegible de logística para el camión {}: se niega el acceso.", patente);
        }
        log.warn("Chofer {} rechazado (403): no está habilitado en el camión {}.", usuario.getIdUsuario(), patente);
        throw new SinPermisoException(SIN_PERMISO);
    }

    /** El id del chofer que opera (para registrar quién inició la ruta); null si no es un chofer. */
    public String idChoferQueOpera() {
        UsuarioLogueado usuario = gestorUsuarioActual.obtener();
        return usuario != null && usuario.getRol() == Rol.CHOFER ? usuario.getIdUsuario() : null;
    }

    private static boolean esAdminOServicio(UsuarioLogueado usuario) {
        return usuario != null && (usuario.getRol() == Rol.ADMIN || usuario.getRol() == Rol.SERVICIO);
    }
}
