package com.donaciones.serviciodonacionesydonantes.config;

public final class SwaggerExamples {

    private SwaggerExamples() {}

    public static final String DONANTE_HUMANA = """
        {
          "tipoPersona": "HUMANA",
          "personaHumana": {
            "nombre": "Ana",
            "apellido": "Pérez",
            "fechaNacimiento": "1995-04-12",
            "genero": "FEMENINO"
          },
          "personaJuridica": null,
          "personaGenerica": {
            "contactos": [
              {
                "tipo": "MAIL",
                "detalle": "ana.perez@mail.com",
                "esPredeterminado": true
              }
            ],
            "direccion": {
              "calle": "Av. Corrientes",
              "numero": 1234,
              "ciudad": "CABA",
              "provincia": "Buenos Aires",
              "pais": "Argentina",
              "departamento": "3A",
              "codigoPostal": "C1043"
            },
            "documento": {
              "tipo": "DNI",
              "detalle": "40111222"
            }
          }
        }
        """;

    public static final String DONANTE_JURIDICA = """
        {
          "tipoPersona": "JURIDICA",
          "personaHumana": null,
          "personaJuridica": {
            "razonSocial": "Alimentos del Sur S.A.",
            "representantes": [
              {
                "nombre": "Luis",
                "apellido": "Gómez",
                "fechaNacimiento": "1980-09-03",
                "genero": "MASCULINO"
              }
            ],
            "tipoJuridico": "EMPRESA",
            "rubro": "Alimentación"
          },
          "personaGenerica": {
            "contactos": [
              {
                "tipo": "MAIL",
                "detalle": "contacto@alimentossur.com",
                "esPredeterminado": true
              }
            ],
            "direccion": {
              "calle": "Av. San Martín",
              "numero": 450,
              "ciudad": "Rosario",
              "provincia": "Santa Fe",
              "pais": "Argentina",
              "departamento": null,
              "codigoPostal": "S2000"
            },
            "documento": {
              "tipo": "CUIT",
              "detalle": "30712345678"
            }
          }
        }
        """;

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
              "fechaVencimiento": "2026-12-31",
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
          "razonSocial": "Comedor Los Amigos",
          "tipoJuridico": "ONG",
          "rubro": "Asistencia alimentaria",
          "contactos": [
            {
              "tipo": "MAIL",
              "detalle": "contacto@comedorlosamigos.org",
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
          "nombre": "Alimentos"
        }
        """;

    public static final String CATEGORIA_INDUMENTARIA = """
        {
          "nombre": "Indumentaria"
        }
        """;

    public static final String SUBCATEGORIA_LECHE = """
        {
          "nombre": "Leche",
          "unidadMedida": "LITRO"
        }
        """;

    public static final String SUBCATEGORIA_ROPA = """
        {
          "nombre": "Ropa",
          "unidadMedida": "UNIDAD"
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
