package com.donaciones.serviciodonacionesydonantes.config;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.seed.ApiLocal;
import com.donaciones.serviciodonacionesydonantes.seed.DatosEjemploSeed;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.media.MediaType;

/**
 * Reemplaza los ids genéricos de los ejemplos de Swagger por los ids reales de los datos de ejemplo
 * ({@link DatosEjemploSeed}), así cada endpoint se puede ejecutar tal cual. Los ids se buscan cada vez
 * que se arma la documentación (springdoc.cache.disabled), porque cambian al recrear la base.
 */
@Component
public class EjemplosSwaggerCustomizer implements OpenApiCustomizer {

    private static final Logger log = LoggerFactory.getLogger(EjemplosSwaggerCustomizer.class);

    private final ApiLocal api;

    public EjemplosSwaggerCustomizer(ApiLocal api) {
        this.api = api;
    }

    private record Ids(UUID ana, UUID alimentosDelSur, UUID comedor, UUID hogarBaja,
                       UUID recurrente, UUID extraordinaria, UUID donacionLeche, UUID donacionArroz) {}

    @Override
    public void customise(OpenAPI openApi) {
        Ids ids;
        try {
            ids = buscarIds();
        } catch (RuntimeException e) {
            log.warn("Swagger queda con los ejemplos genéricos: no se encontraron los datos de ejemplo ({})", e.getMessage());
            return;
        }
        openApi.getPaths().forEach((ruta, item) -> item.readOperationsMap().forEach((metodo, operacion) ->
            personalizar(ruta.replaceFirst("^/api", ""), metodo, operacion, ids)));
    }

    private Ids buscarIds() {
        UUID ana = api.idDonante(DatosEjemploSeed.DNI_ANA).orElseThrow();
        UUID alimentosDelSur = api.idDonante(DatosEjemploSeed.CUIT_ALIMENTOS_DEL_SUR).orElseThrow();
        UUID comedor = api.idEntidad(DatosEjemploSeed.CUIT_COMEDOR).orElseThrow();
        return new Ids(
            ana,
            alimentosDelSur,
            comedor,
            api.idEntidad(DatosEjemploSeed.CUIT_HOGAR_BAJA).orElse(null),
            api.idNecesidad(comedor, "RECURRENTE", "Leche").orElse(null),
            api.idNecesidad(comedor, "EXTRAORDINARIA", "Ropa").orElse(null),
            api.idDonacion(alimentosDelSur, "Leche", "EN_DEPOSITO").orElse(null),
            api.idDonacion(ana, "Arroz", "EN_DEPOSITO").orElse(null)
        );
    }

    private void personalizar(String ruta, PathItem.HttpMethod metodo, Operation operacion, Ids ids) {
        if (operacion.getParameters() != null) {
            operacion.getParameters().stream()
                .filter(p -> "path".equals(p.getIn()) && p.getExample() != null && esUuid(p.getExample().toString()))
                .forEach(p -> idPara(ruta, metodo, ids).ifPresent(id -> p.setExample(id.toString())));
        }
        if (ruta.equals("/asignaciones/asignar") && ids.donacionLeche() != null) {
            // La necesidad tiene que estar entre las opciones de la donación: se toma la primera.
            api.idPrimeraNecesidadPosible(ids.donacionLeche()).ifPresent(idNecesidad ->
                reemplazarEjemplosDelCuerpo(operacion, Map.of(
                    "idDonacion", ids.donacionLeche().toString(),
                    "idNecesidad", idNecesidad.toString()
                )));
        }
    }

    /** Qué dato de ejemplo usa cada ruta. */
    private static Optional<UUID> idPara(String ruta, PathItem.HttpMethod metodo, Ids ids) {
        UUID id;
        if (ruta.equals("/donantes/{idDonante}/donaciones")) {
            id = ids.alimentosDelSur(); // la donación de ejemplo la entrega Ana como representante
        } else if (ruta.startsWith("/donantes/")) {
            id = ids.ana();
        } else if (ruta.startsWith("/entidades/")) {
            id = metodo == PathItem.HttpMethod.DELETE ? ids.hogarBaja() : ids.comedor();
        } else if (ruta.startsWith("/necesidades/recurrente/{idEntidad}") || ruta.startsWith("/necesidades/extraordinaria/{idEntidad}")) {
            id = ids.comedor();
        } else if (ruta.startsWith("/necesidades/extraordinaria/")
                || (ruta.startsWith("/necesidades/{id}") && (metodo == PathItem.HttpMethod.DELETE || ruta.endsWith("/reactivar")))) {
            // La baja y la reactivación usan la extraordinaria, así la recurrente queda para asignar.
            id = ids.extraordinaria();
        } else if (ruta.startsWith("/necesidades/")) {
            id = ids.recurrente();
        } else if (ruta.endsWith("/vencida")) {
            id = ids.donacionArroz();
        } else if (ruta.startsWith("/donaciones-independientes/") || ruta.startsWith("/asignaciones/posibles/")) {
            id = ids.donacionLeche();
        } else {
            id = null;
        }
        return Optional.ofNullable(id);
    }

    private static void reemplazarEjemplosDelCuerpo(Operation operacion, Object valor) {
        if (operacion.getRequestBody() == null || operacion.getRequestBody().getContent() == null) {
            return;
        }
        for (MediaType tipo : operacion.getRequestBody().getContent().values()) {
            if (tipo.getExamples() != null) {
                for (Example ejemplo : tipo.getExamples().values()) {
                    ejemplo.setValue(valor);
                }
            }
        }
    }

    private static boolean esUuid(String texto) {
        try {
            UUID.fromString(texto);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
