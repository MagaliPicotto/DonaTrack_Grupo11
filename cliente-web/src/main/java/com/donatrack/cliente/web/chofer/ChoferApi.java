package com.donatrack.cliente.web.chofer;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.donatrack.cliente.conexiones.ConexionBroker;
import com.donatrack.cliente.conexiones.ConexionDonaciones;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.seguridad.UsuarioActual;
import com.donatrack.cliente.seguridad.UsuarioWeb;
import com.donatrack.cliente.web.admin.AdminApiRest;
import com.donatrack.cliente.web.admin.AdminDatos.ParadaRuta;
import com.donatrack.cliente.web.admin.AdminDatos.RutaDetalle;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * Lo que ve y hace el chofer logueado, contra el broker: sus camiones (en los que está habilitado), la hoja de ruta
 * del día de un camión e iniciarla. El broker verifica con el token que el camión sea suyo; las entregas las confirma
 * la entidad al recibir.
 */
@Component
public class ChoferApi {

    private final ConexionBroker broker;
    private final ConexionDonaciones donaciones;

    public ChoferApi(ConexionBroker broker, ConexionDonaciones donaciones) {
        this.broker = broker;
        this.donaciones = donaciones;
    }

    /** Id de usuario del chofer logueado: es el que el admin habilita en cada camión. */
    public String idChofer() {
        UsuarioWeb usuario = UsuarioActual.obtener();
        if (usuario == null || usuario.getIdUsuario() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No hay un chofer logueado.");
        }
        return usuario.getIdUsuario();
    }

    /** Patentes de los camiones en los que está habilitado (broker: GET /choferes/{idChofer}/camiones). */
    public List<String> patentes() {
        JsonNode lista = broker.getRequest("/choferes/" + idChofer() + "/camiones", null, JsonNode.class);
        List<String> patentes = new ArrayList<>();
        if (lista != null) {
            lista.forEach(c -> patentes.add(c.path("patente").asText()));
        }
        return patentes;
    }

    /** Hoja de ruta de hoy del camión (broker: GET /rutas/detalle); vacío si ese camión no tiene ruta hoy. */
    public Optional<RutaDetalle> rutaDeHoy(String patente) {
        LocalDate hoy = LocalDate.now();
        JsonNode r;
        try {
            r = broker.sinAviso().getRequest("/rutas/detalle", Map.of("patente", patente, "fecha", hoy.toString()),
                    JsonNode.class);
        } catch (ConexionException e) {
            if (e.getEstado() == 404) {
                return Optional.empty();
            }
            throw e;
        }
        if (r == null) {
            return Optional.empty();
        }
        List<ParadaRuta> paradas = new ArrayList<>();
        for (JsonNode p : r.path("paradas")) {
            JsonNode estado = p.path("estado");
            paradas.add(AdminApiRest.parada(p.path("orden").asInt(paradas.size() + 1), p.path("direccionEntrega"),
                    estado.isNull() || estado.isMissingNode() ? null : estado.asText(), p.path("idsDonaciones"), Map.of()));
        }
        JsonNode chofer = r.path("idChofer");
        JsonNode inicio = r.path("fechaInicio");
        JsonNode fin = r.path("fechaFin");
        return Optional.of(new RutaDetalle(patente, hoy, paradas,
                r.path("latitudCamion").isNumber() ? r.path("latitudCamion").asDouble() : null,
                r.path("longitudCamion").isNumber() ? r.path("longitudCamion").asDouble() : null,
                chofer.isNull() || chofer.isMissingNode() ? null : chofer.asText(),
                inicio.isNull() || inicio.isMissingNode() ? null : AdminApiRest.instante(inicio.asText()),
                r.path("paradaActual").asInt(0),
                fin.isNull() || fin.isMissingNode() ? null : AdminApiRest.instante(fin.asText())));
    }

    /**
     * Inicia la ruta de hoy (donaciones: POST /rutas/iniciar). Donaciones le pide al broker que la inicie con el token
     * de este chofer y pasa a EN_TRASLADO las donaciones de sus paradas. Si ya la inició otro, 409 (ConexionException).
     */
    public void iniciar(String patente) {
        donaciones.postRequest("/rutas/iniciar", Map.of("patente", patente, "fecha", LocalDate.now().toString()), null,
                String.class);
    }

    /**
     * Pasa a la siguiente parada (broker: GET /rutas/siguiente; logística avanza el recorrido cada vez que se llama, por
     * eso solo se usa desde un botón). Si la ruta la sigue otro chofer, 409 (ConexionException).
     */
    public void siguiente(String patente) {
        broker.getRequest("/rutas/siguiente", Map.of("patente", patente, "fecha", LocalDate.now().toString()), String.class);
    }

    /** Termina el recorrido (broker: POST /rutas/finalizar); 409 si quedan paradas o la sigue otro chofer. */
    public void finalizar(String patente) {
        broker.postRequest("/rutas/finalizar", Map.of("patente", patente, "fecha", LocalDate.now().toString()), null,
                String.class);
    }
}
