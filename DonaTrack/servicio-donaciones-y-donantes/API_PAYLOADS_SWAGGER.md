# Payloads de prueba para Swagger

Base URL sugerida: `http://localhost:8080`

## Donantes

### POST `/donantes`

#### Crear donante persona humana
```json
{
  "tipoPersona": "HUMANA",
  "personaHumana": {
    "nombre": "Juan",
    "apellido": "Perez",
    "fechaNacimiento": "1990-05-10",
    "genero": "MASCULINO"
  },
  "personaJuridica": null,
  "personaGenerica": {
    "contactos": [
      {
        "tipo": "MAIL",
        "detalle": "juan.perez@mail.com",
        "esPredeterminado": true
      },
      {
        "tipo": "WHATSAPP",
        "detalle": "+5491134567890",
        "esPredeterminado": false
      }
    ],
    "direccion": {
      "calle": "Av Siempre Viva",
      "numero": 742,
      "ciudad": "Springfield",
      "provincia": "Buenos Aires",
      "pais": "Argentina",
      "departamento": "A",
      "codigoPostal": "1000"
    },
    "documento": {
      "tipo": "DNI",
      "detalle": "30111222"
    }
  }
}
```

#### Crear donante persona juridica
```json
{
  "tipoPersona": "JURIDICA",
  "personaHumana": null,
  "personaJuridica": {
    "razonSocial": "Fundacion Manos Solidarias",
    "representantes": [
      {
        "nombre": "Maria",
        "apellido": "Gomez",
        "fechaNacimiento": "1985-08-21",
        "genero": "FEMENINO"
      }
    ],
    "tipoJuridico": "ONG",
    "rubro": "Accion Social"
  },
  "personaGenerica": {
    "contactos": [
      {
        "tipo": "MAIL",
        "detalle": "contacto@manossolidarias.org",
        "esPredeterminado": true
      },
      {
        "tipo": "SMS",
        "detalle": "1122334455",
        "esPredeterminado": false
      }
    ],
    "direccion": {
      "calle": "Belgrano",
      "numero": 123,
      "ciudad": "La Plata",
      "provincia": "Buenos Aires",
      "pais": "Argentina",
      "departamento": "Centro",
      "codigoPostal": "1900"
    },
    "documento": {
      "tipo": "CUIT",
      "detalle": "30712345678"
    }
  }
}
```

### PUT `/donantes/{id}`
Usa el mismo body que `POST /donantes`.

### GET `/donantes`
Sin payload.

### GET `/donantes/{id}`
Sin payload.

### GET `/donantes/personas-humanas?documento=30111222`
Sin body. Query param:
```text
documento=30111222
```

### POST `/donantes/{id}/contactos`
```json
{
  "tipo": "MAIL",
  "detalle": "nuevo.mail@test.com",
  "esPredeterminado": false
}
```

### DELETE `/donantes/{id}/contactos/{tipoContacto}`
Sin body. Ejemplo path param:
```text
/donantes/1/contactos/MAIL
```

### PATCH `/donantes/{id}/contacto-predeterminado`
```json
{
  "tipo": "WHATSAPP"
}
```

### PATCH `/donantes/{id}/direccion`
```json
{
  "calle": "Mitre",
  "numero": 456,
  "ciudad": "Quilmes",
  "provincia": "Buenos Aires",
  "pais": "Argentina",
  "departamento": "Sur",
  "codigoPostal": "1878"
}
```

### POST `/donantes/csv?archivo=donantes.csv`
Sin body. Query param:
```text
archivo=donantes.csv
```

## Donaciones

### POST `/donantes/{idDonante}/donaciones`
```json
{
  "descripcion": "Donacion de alimentos y ropa",
  "representante": {
    "nombre": "Ana",
    "apellido": "Lopez",
    "fechaNacimiento": "1992-03-14",
    "genero": "FEMENINO"
  },
  "bienes": [
    {
      "tipoBien": "PERECEDERO",
      "subcategoria": "Arroz",
      "unidad": "GRAMOS",
      "descripcion": "Bolsa de arroz 1kg",
      "cantidad": 1000,
      "rutaFoto": "https://example.com/arroz.jpg",
      "fechaVencimiento": "2026-12-31",
      "usado": null
    },
    {
      "tipoBien": "USABLE",
      "subcategoria": "Ropa de abrigo",
      "unidad": "UNIDAD",
      "descripcion": "Campera talle M",
      "cantidad": 2,
      "rutaFoto": "https://example.com/campera.jpg",
      "fechaVencimiento": null,
      "usado": true
    },
    {
      "tipoBien": "COMUN",
      "subcategoria": "Botella de agua",
      "unidad": "LITROS",
      "descripcion": "Agua mineral",
      "cantidad": 2,
      "rutaFoto": "https://example.com/agua.jpg",
      "fechaVencimiento": null,
      "usado": false
    }
  ]
}
```

### GET `/donantes/{idDonante}/donaciones-independientes`
Sin body. Query params opcionales:
```text
fechaDesde=2026-01-01
fechaHasta=2026-12-31
```

### GET `/personas/{tipoDocumento}/{documento}/donaciones-independientes`
Sin body. Ejemplo:
```text
/personas/DNI/30111222/donaciones-independientes?fechaDesde=2026-01-01&fechaHasta=2026-12-31
```

### GET `/donaciones-independientes/{id}`
Sin body.

## Asignaciones

### GET `/asignaciones/posibles?idDonante=1`
Sin body. Query param:
```text
idDonante=1
```

### GET `/asignaciones/realizadas`
Sin body.

### POST `/asignaciones/asignar?idAsigPos=1&indexEntidad=0`
Sin body. Query params:
```text
idAsigPos=1
indexEntidad=0
```

## Entidades beneficiarias

### POST `/entidades`
```json
{
  "razonSocial": "Comedor Esperanza",
  "tipo": "ONG",
  "rubro": "Alimentacion",
  "tipoDocumento": "CUIT",
  "detalleDocumento": "30799888776",
  "direccion": "Calle 12 345, La Plata"
}
```

### PUT `/entidades/{documento}`
Usa el mismo body que `POST /entidades`.

### GET `/entidades`
Sin body.

### GET `/entidades/{documento}`
Sin body.

### DELETE `/entidades/{documento}`
Sin body.

## Necesidades

### POST `/necesidades/recurrente`
```json
{
  "nombreSubcategoria": "Leche",
  "descripcion": "Leche para merendero",
  "cantidad": 50,
  "documentoEntidad": "30799888776"
}
```

### POST `/necesidades/extraordinaria`
```json
{
  "nombreSubcategoria": "Colchon",
  "descripcion": "Colchones para familias evacuadas",
  "cantidad": 10,
  "documentoEntidad": "30799888776",
  "situacion": "Inundacion"
}
```

### PUT `/necesidades/recurrente/{id}`
Usa el mismo body que `POST /necesidades/recurrente`.

### PUT `/necesidades/extraordinaria/{id}`
Usa el mismo body que `POST /necesidades/extraordinaria`.

### GET `/necesidades/{id}`
Sin body.

### DELETE `/necesidades/{id}`
Sin body.

## Valores de enums utiles

### `TipoContacto`
```text
WHATSAPP
SMS
MAIL
```

### `Genero`
```text
FEMENINO
MASCULINO
OTRO
```

### `TipoDocumento`
```text
DNI
CUIT
PASAPORTE
```

### `TipoJuridico`
```text
GUBERNAMENTAL
ONG
EMPRESA
INSTITUCION
```

### `TipoBien`
```text
COMUN
PERECEDERO
USABLE
```

### `Unidad`
```text
GRAMOS
LITROS
METROS
UNIDAD
```
