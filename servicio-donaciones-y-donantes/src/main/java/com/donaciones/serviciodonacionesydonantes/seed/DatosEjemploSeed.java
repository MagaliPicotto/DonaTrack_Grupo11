package com.donaciones.serviciodonacionesydonantes.seed;

import java.time.LocalDate;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;

/**
 * Seed: carga datos de ejemplo para que los endpoints de Swagger se puedan ejecutar con sus ejemplos
 * (ver {@code EjemplosSwaggerCustomizer}). Los da de alta por la propia API, así pasan por las mismas
 * validaciones que cualquier pedido. Carga solo lo que falta, así que se puede correr en cada arranque.
 *
 * Los datos no chocan con los del test de integración de estados, que usa nombres y documentos propios.
 */
@Component
public class DatosEjemploSeed {

    private static final Logger log = LoggerFactory.getLogger(DatosEjemploSeed.class);

    public static final String DNI_ANA = "40111222";
    public static final String CUIT_ALIMENTOS_DEL_SUR = "30712345678";
    public static final String CUIT_COMEDOR = "30555555555";
    public static final String CUIT_HOGAR_BAJA = "30777777777";

    private final ApiLocal api;
    private final boolean habilitado;

    public DatosEjemploSeed(ApiLocal api, @Value("${app.seed.datos-ejemplo:true}") boolean habilitado) {
        this.api = api;
        this.habilitado = habilitado;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void cargar() {
        if (!habilitado) {
            return;
        }
        try {
            cargarLoQueFalta();
            // Para que GET /asignaciones/posibles/{id} ya tenga opciones para la donación de ejemplo.
            api.post("/asignaciones/generar-posibles", "");
            log.info("Datos de ejemplo listos");
        } catch (RuntimeException e) {
            log.warn("No se pudieron cargar los datos de ejemplo: {}", e.getMessage());
        }
    }

    /** Cada dato se carga solo si falta, así el seed se puede correr sobre una base con datos. */
    private void cargarLoQueFalta() {
        LocalDate hoy = LocalDate.now();

        crearSiNoExiste("/categorias", "{\"nombre\":\"Alimentos\"}");
        crearSiNoExiste("/categorias/Alimentos/subcategorias", "{\"nombre\":\"Leche\",\"unidadMedida\":\"LITRO\"}");
        crearSiNoExiste("/categorias/Alimentos/subcategorias", "{\"nombre\":\"Arroz\",\"unidadMedida\":\"KILOGRAMO\"}");
        crearSiNoExiste("/categorias", "{\"nombre\":\"Indumentaria\"}");
        crearSiNoExiste("/categorias/Indumentaria/subcategorias", "{\"nombre\":\"Ropa\",\"unidadMedida\":\"UNIDAD\"}");

        if (api.idDonante(DNI_ANA).isEmpty()) {
            api.post("/donantes", ANA);
        }
        if (api.idDonante(CUIT_ALIMENTOS_DEL_SUR).isEmpty()) {
            api.post("/donantes", ALIMENTOS_DEL_SUR);
        }
        UUID ana = api.idDonante(DNI_ANA).orElseThrow();
        UUID alimentosDelSur = api.idDonante(CUIT_ALIMENTOS_DEL_SUR).orElseThrow();

        if (api.idEntidad(CUIT_COMEDOR).isEmpty()) {
            api.post("/entidades", COMEDOR);
        }
        if (api.idEntidad(CUIT_HOGAR_BAJA).isEmpty()) {
            try {
                api.post("/entidades", HOGAR_BAJA);
            } catch (HttpClientErrorException.Conflict dadaDeBaja) {
                // Ya se la dio de baja desde Swagger: su persona queda y no se puede volver a crear.
            }
        }
        UUID comedor = api.idEntidad(CUIT_COMEDOR).orElseThrow();

        if (api.idNecesidad(comedor, "RECURRENTE", "Leche").isEmpty()) {
            api.post("/necesidades/recurrente/{id}", """
                {"subcategoria":"Leche","descripcion":"Leche para el desayuno del comedor","cantidadSolicitada":50,
                 "tipoPeriodo":"MENSUAL","inicioPeriodo":"%s"}
                """.formatted(hoy), comedor);
        }
        if (api.idNecesidad(comedor, "EXTRAORDINARIA", "Ropa").isEmpty()) {
            api.post("/necesidades/extraordinaria/{id}", """
                {"subcategoria":"Ropa","descripcion":"Abrigos por ola de frío","cantidadSolicitada":30,
                 "situacion":"Emergencia climática"}
                """, comedor);
        }

        // Swagger asigna y vence estas donaciones: si ya no quedan en depósito se cargan otras.
        if (api.idDonacion(ana, "Arroz", "EnDeposito").isEmpty()) {
            api.post("/donantes/{id}/donaciones", """
                {"descripcion":"Arroz para el comedor",
                 "bienes":[
                   {"tipoBien":"PERECEDERO","subcategoria":"Arroz","unidad":"KILOGRAMO","descripcion":"Arroz largo fino",
                    "cantidad":5,"rutaFoto":"https://ejemplo.com/arroz.jpg","fechaVencimiento":"%s","usado":null}]}
                """.formatted(hoy.plusMonths(6)), ana);
        }
        if (api.idDonacion(alimentosDelSur, "Leche", "EnDeposito").isPresent()) {
            return;
        }
        // La empresa dona leche y ropa, y la entrega Ana como representante.
        api.post("/donantes/{id}/donaciones", """
            {"descripcion":"Donación de alimentos y ropa",
             "representante":{"tipoDocumento":"DNI","numeroDocumento":"%s"},
             "bienes":[
               {"tipoBien":"PERECEDERO","subcategoria":"Leche","unidad":"LITRO","descripcion":"Leche entera en tetra pack",
                "cantidad":20,"rutaFoto":"https://ejemplo.com/leche.jpg","fechaVencimiento":"%s","usado":null},
               {"tipoBien":"USABLE","subcategoria":"Ropa","unidad":"UNIDAD","descripcion":"Abrigos de invierno",
                "cantidad":10,"rutaFoto":"https://ejemplo.com/abrigos.jpg","fechaVencimiento":null,"usado":false}]}
            """.formatted(DNI_ANA, hoy.plusMonths(3)), alimentosDelSur);
    }

    /** Categorías y subcategorías: la API responde 409 si ya existen. */
    private void crearSiNoExiste(String uri, String cuerpo) {
        try {
            api.post(uri, cuerpo);
        } catch (HttpClientErrorException.Conflict yaExiste) {
            // ya estaba cargada
        }
    }

    private static final String ANA = """
        {"tipoPersona":"HUMANA",
         "personaHumana":{"nombre":"Ana","apellido":"Pérez","fechaNacimiento":"1995-04-12","genero":"FEMENINO"},
         "personaJuridica":null,
         "personaGenerica":{
           "contactos":[{"tipo":"MAIL","detalle":"ana.perez@example.com","esPredeterminado":true}],
           "direccion":{"calle":"Av. Corrientes","numero":1234,"ciudad":"CABA","provincia":"Buenos Aires",
                        "pais":"Argentina","departamento":"3A","codigoPostal":"C1043"},
           "documento":{"tipo":"DNI","detalle":"%s"}}}
        """.formatted(DNI_ANA);

    private static final String ALIMENTOS_DEL_SUR = """
        {"tipoPersona":"JURIDICA",
         "personaHumana":null,
         "personaJuridica":{"razonSocial":"Alimentos del Sur S.A.",
           "representantes":[{"nombre":"Luis","apellido":"Gómez","fechaNacimiento":"1980-09-03","genero":"MASCULINO"}],
           "tipoJuridico":"EMPRESA","rubro":"Alimentación"},
         "personaGenerica":{
           "contactos":[{"tipo":"MAIL","detalle":"contacto@alimentossur.example.com","esPredeterminado":true}],
           "direccion":{"calle":"Av. San Martín","numero":450,"ciudad":"Rosario","provincia":"Santa Fe",
                        "pais":"Argentina","departamento":null,"codigoPostal":"S2000"},
           "documento":{"tipo":"CUIT","detalle":"%s"}}}
        """.formatted(CUIT_ALIMENTOS_DEL_SUR);

    private static final String COMEDOR = """
        {"razonSocial":"Comedor Los Amigos","tipoJuridico":"ONG","rubro":"Asistencia alimentaria",
         "contactos":[{"tipo":"MAIL","detalle":"contacto@comedorlosamigos.example.org","esPredeterminado":true}],
         "direccion":{"calle":"Av. Rivadavia","numero":2100,"ciudad":"CABA","provincia":"Buenos Aires",
                      "pais":"Argentina","departamento":null,"codigoPostal":"C1406"},
         "documento":{"tipo":"CUIT","detalle":"%s"}}
        """.formatted(CUIT_COMEDOR);

    private static final String HOGAR_BAJA = """
        {"razonSocial":"Hogar Esperanza","tipoJuridico":"ONG","rubro":"Hogar de día",
         "contactos":[{"tipo":"MAIL","detalle":"contacto@hogaresperanza.example.org","esPredeterminado":true}],
         "direccion":{"calle":"Calle 7","numero":800,"ciudad":"La Plata","provincia":"Buenos Aires",
                      "pais":"Argentina","departamento":null,"codigoPostal":"B1900"},
         "documento":{"tipo":"CUIT","detalle":"%s"}}
        """.formatted(CUIT_HOGAR_BAJA);
}
