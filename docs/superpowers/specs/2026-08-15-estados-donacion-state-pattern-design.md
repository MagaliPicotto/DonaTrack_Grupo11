# Design: Estados de donación con patrón State

**Fecha:** 2026-08-15  
**Servicio:** `servicio-donaciones-y-donantes`  
**Paquete:** `com.donaciones.serviciodonacionesydonantes.donaciones.dominio`

## Objetivo

Reemplazar el enum `TipoEstadoDonacion` por una jerarquía de clases (patrón State), de modo que el tipo de estado no se filtre como enum en cada lugar que modifica el estado de una donación. Cada estado concreto sabe responder si es asignado; solo `Asignado` retorna `true`.

## Contexto actual

- `EstadoDonacion` es una clase concreta con `fechaCambio` y `TipoEstadoDonacion tipoEstado`.
- `esAsignado()` compara contra `TipoEstadoDonacion.ASIGNADO`.
- `DonacionIndependiente` inicia en `EN_DEPOSITO` y expone `cambiarEstado(TipoEstadoDonacion)`.
- El enum casi no se usa fuera del dominio de donaciones.

## Decisiones

| Decisión | Elección |
|----------|----------|
| Forma del State | Clase abstracta + subclasses concretas |
| Cómo cambiar estado | Métodos dedicados en `DonacionIndependiente` |
| Enum `TipoEstadoDonacion` | Eliminarlo por completo |
| Validación de transiciones | Ninguna por ahora |
| Empaquetado | Todo en `donaciones.dominio` (sin subpaquetes) |

## Arquitectura

### Jerarquía de estados

```
EstadoDonacion (abstract)
├── EnDeposito
├── Asignado          // esAsignado() → true
├── ListoParaEntregar
├── EnTraslado
├── Entregado
├── EntregaFallida
└── Vencido
```

**`EstadoDonacion` (abstracta):**

- Atributo: `fechaCambio: LocalDate`
- Constructor que recibe `fechaCambio`
- Getter/setter de `fechaCambio` (alineado al estilo actual del dominio)
- `esAsignado(): boolean` con implementación por defecto `return false`

**Subclasses concretas:**

- Constructor que recibe `LocalDate fechaCambio` y llama a `super(fechaCambio)`
- Solo `Asignado` overridea `esAsignado()` retornando `true`
- El resto no redefine `esAsignado()`

Todas las clases viven en:

`.../donaciones/dominio/`

Sin crear paquetes adicionales dentro de `dominio`.

### Eliminación

- Borrar `TipoEstadoDonacion.java`
- Quitar el campo `tipoEstado` y sus accessors de lo que hoy es `EstadoDonacion`

### `DonacionIndependiente`

- Si `historialEstados` está vacío al construir, agregar `new EnDeposito(this.fecha)`
- `estadoActual()`: último elemento del historial
- `asignado()`: `estadoActual().esAsignado()`
- Reemplazar `cambiarEstado(TipoEstadoDonacion)` por métodos dedicados:
  - `marcarEnDeposito()`
  - `marcarAsignado()`
  - `marcarListoParaEntregar()`
  - `marcarEnTraslado()`
  - `marcarEntregado()`
  - `marcarEntregaFallida()`
  - `marcarVencido()`
- Cada método crea la subclass con `LocalDate.now()`, la agrega al historial y la retorna
- Helper privado `agregarEstado(EstadoDonacion)` para no duplicar lógica
- Sin validar si la transición es “legal”

## Fuera de alcance

- Reglas de transición entre estados
- Persistencia / mapeo JPA / discriminadores
- Cambios de API REST o DTOs (no dependen del enum hoy)
- Comportamiento adicional por estado (más allá de `esAsignado`)

## Pruebas

Unitarias mínimas:

1. `new Asignado(fecha).esAsignado()` → `true`
2. Resto de estados → `esAsignado()` → `false`
3. `DonacionIndependiente` nueva → estado actual es `EnDeposito` y `asignado()` es `false`
4. Tras `marcarAsignado()` → `asignado()` es `true` y el historial crece

## Criterios de éxito

- No existe `TipoEstadoDonacion` en el código
- El tipo de estado se expresa solo por la clase concreta en el historial
- Solo `Asignado` responde `true` a `esAsignado()`
- Los cambios de estado se hacen por métodos dedicados, sin pasar un enum
- Todo el código de estados queda en el paquete/carpeta `dominio`
