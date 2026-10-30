package com.donaciones.serviciodonacionesydonantes.config;

/**
 * Ejemplos de Swagger. Los de alta usan datos nuevos (no chocan con los datos de ejemplo del seed) y los
 * de modificación apuntan a los datos de ejemplo; los ids los completa {@link EjemplosSwaggerCustomizer}.
 * Los mails son de example.com para no escribirle a nadie real.
 */
public final class SwaggerExamples {

    private SwaggerExamples() {}

    public static final String DONANTE_HUMANA = """
        {
          "tipoPersona": "HUMANA",
          "personaHumana": {
            "nombre": "Martina",
            "apellido": "López",
            "fechaNacimiento": "1998-07-21",
            "genero": "FEMENINO"
          },
          "personaJuridica": null,
          "personaGenerica": {
            "contactos": [
              {
                "tipo": "MAIL",
                "detalle": "martina.lopez@example.com",
                "esPredeterminado": true
              }
            ],
            "direccion": {
              "calle": "Av. Callao",
              "numero": 500,
              "ciudad": "CABA",
              "provincia": "Buenos Aires",
              "pais": "Argentina",
              "departamento": "5B",
              "codigoPostal": "C1022"
            },
            "documento": {
              "tipo": "DNI",
              "detalle": "41222333"
            }
          }
        }
        """;

    public static final String DONANTE_JURIDICA = """
        {
          "tipoPersona": "JURIDICA",
          "personaHumana": null,
          "personaJuridica": {
            "razonSocial": "Distribuidora Norte S.R.L.",
            "representantes": [
              {
                "nombre": "Carlos",
                "apellido": "Díaz",
                "fechaNacimiento": "1975-02-14",
                "genero": "MASCULINO"
              }
            ],
            "tipoJuridico": "EMPRESA",
            "rubro": "Distribución"
          },
          "personaGenerica": {
            "contactos": [
              {
                "tipo": "MAIL",
                "detalle": "contacto@distribuidoranorte.example.com",
                "esPredeterminado": true
              }
            ],
            "direccion": {
              "calle": "Bv. San Juan",
              "numero": 320,
              "ciudad": "Córdoba",
              "provincia": "Córdoba",
              "pais": "Argentina",
              "departamento": null,
              "codigoPostal": "X5000"
            },
            "documento": {
              "tipo": "CUIT",
              "detalle": "30798765432"
            }
          }
        }
        """;

    /** Modificación de Ana Pérez, la donante de ejemplo (mismo documento). */
    public static final String DONANTE_HUMANA_MODIFICACION = """
        {
          "tipoPersona": "HUMANA",
          "personaHumana": {
            "nombre": "Ana María",
            "apellido": "Pérez",
            "fechaNacimiento": "1995-04-12",
            "genero": "FEMENINO"
          },
          "personaJuridica": null,
          "personaGenerica": {
            "contactos": [
              {
                "tipo": "MAIL",
                "detalle": "ana.perez@example.com",
                "esPredeterminado": true
              }
            ],
            "direccion": {
              "calle": "Av. Corrientes",
              "numero": 1500,
              "ciudad": "CABA",
              "provincia": "Buenos Aires",
              "pais": "Argentina",
              "departamento": "8C",
              "codigoPostal": "C1043"
            },
            "documento": {
              "tipo": "DNI",
              "detalle": "40111222"
            }
          }
        }
        """;

    /** La dona Alimentos del Sur y la entrega Ana Pérez como representante (los dos son datos de ejemplo). */
    public static final String REGISTRAR_DONACION = """
        {
          "descripcion": "Donación de alimentos y ropa",
          "representante": {
            "tipoDocumento": "DNI",
            "numeroDocumento": "40111222"
          },
          "bienes": [
            {
              "tipoBien": "PERECEDERO",
              "subcategoria": "Leche",
              "unidad": "LITRO",
              "descripcion": "Leche entera en tetra pack",
              "cantidad": 20,
              "rutaFoto": "https://ejemplo.com/leche.jpg",
              "fechaVencimiento": "2027-03-31",
              "usado": null
            },
            {
              "tipoBien": "USABLE",
              "subcategoria": "Ropa",
              "unidad": "UNIDAD",
              "descripcion": "Abrigos de invierno",
              "cantidad": 10,
              "rutaFoto": "https://ejemplo.com/abrigos.jpg",
              "fechaVencimiento": null,
              "usado": false
            }
          ]
        }
        """;

    public static final String ENTIDAD_BENEFICIARIA = """
        {
          "razonSocial": "Merendero Los Pibes",
          "tipoJuridico": "ONG",
          "rubro": "Merienda infantil",
          "contactos": [
            {
              "tipo": "MAIL",
              "detalle": "contacto@merenderolospibes.example.org",
              "esPredeterminado": true
            }
          ],
          "direccion": {
            "calle": "Av. Belgrano",
            "numero": 900,
            "ciudad": "Rosario",
            "provincia": "Santa Fe",
            "pais": "Argentina",
            "departamento": null,
            "codigoPostal": "S2000"
          },
          "documento": {
            "tipo": "CUIT",
            "detalle": "30666666666"
          }
        }
        """;

    /** Modificación del Comedor Los Amigos, la entidad de ejemplo (mismo CUIT). */
    public static final String ENTIDAD_BENEFICIARIA_MODIFICACION = """
        {
          "razonSocial": "Comedor Los Amigos",
          "tipoJuridico": "ONG",
          "rubro": "Asistencia alimentaria y merienda",
          "contactos": [
            {
              "tipo": "MAIL",
              "detalle": "contacto@comedorlosamigos.example.org",
              "esPredeterminado": true
            }
          ],
          "direccion": {
            "calle": "Av. Rivadavia",
            "numero": 2100,
            "ciudad": "CABA",
            "provincia": "Buenos Aires",
            "pais": "Argentina",
            "departamento": null,
            "codigoPostal": "C1406"
          },
          "documento": {
            "tipo": "CUIT",
            "detalle": "30555555555"
          }
        }
        """;

    public static final String NECESIDAD_RECURRENTE = """
        {
          "subcategoria": "Leche",
          "descripcion": "Leche para el desayuno del comedor",
          "cantidadSolicitada": 50,
          "tipoPeriodo": "MENSUAL",
          "inicioPeriodo": "2026-11-01"
        }
        """;

    public static final String NECESIDAD_RECURRENTE_MODIFICACION = """
        {
          "descripcion": "Leche para el desayuno y la merienda",
          "cantidadSolicitada": 60,
          "tipoPeriodo": "QUINCENAL"
        }
        """;

    public static final String NECESIDAD_EXTRAORDINARIA = """
        {
          "subcategoria": "Ropa",
          "descripcion": "Abrigos por ola de frío",
          "cantidadSolicitada": 30,
          "situacion": "Emergencia climática"
        }
        """;

    public static final String NECESIDAD_EXTRAORDINARIA_MODIFICACION = """
        {
          "descripcion": "Abrigos para adultos por ola de frío",
          "cantidadSolicitada": 40
        }
        """;

    public static final String CATEGORIA = """
        {
          "nombre": "Higiene"
        }
        """;

    public static final String CATEGORIA_UTILES = """
        {
          "nombre": "Útiles escolares"
        }
        """;

    public static final String SUBCATEGORIA_FIDEOS = """
        {
          "nombre": "Fideos",
          "unidadMedida": "KILOGRAMO"
        }
        """;

    public static final String SUBCATEGORIA_ACEITE = """
        {
          "nombre": "Aceite",
          "unidadMedida": "LITRO"
        }
        """;

    public static final String ASIGNAR_DONACION = """
        {
          "idDonacion": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
          "idNecesidad": "9b2c7e1a-4d3f-4f6e-8a51-0c1d2e3f4a5b"
        }
        """;

    public static final String CONTACTO = """
        {
          "tipo": "WHATSAPP",
          "detalle": "+5491112345678",
          "esPredeterminado": false
        }
        """;

    public static final String CAMBIAR_CONTACTO = """
        {
          "tipo": "MAIL"
        }
        """;

    public static final String DIRECCION = """
        {
          "calle": "Av. Corrientes",
          "numero": 1234,
          "ciudad": "CABA",
          "provincia": "Buenos Aires",
          "pais": "Argentina",
          "departamento": "3A",
          "codigoPostal": "C1043"
        }
        """;
}
