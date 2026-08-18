# Estados de donación (patrón State) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Reemplazar el enum `TipoEstadoDonacion` por una jerarquía de clases State en el dominio de donaciones, con métodos dedicados en `DonacionIndependiente` para cambiar de estado.

**Architecture:** `EstadoDonacion` se vuelve abstracta con `fechaCambio` y `esAsignado()` default `false`. Siete subclasses concretas en el mismo paquete `donaciones.dominio`; solo `Asignado` overridea a `true`. `DonacionIndependiente` deja de recibir el enum y expone `marcar*()` que agregan instancias al historial.

**Tech Stack:** Java 17, Spring Boot 4.1.0, JUnit 5 (vía `spring-boot-starter-webmvc-test`), Maven Wrapper (`./mvnw`).

**Spec:** `docs/superpowers/specs/2026-08-15-estados-donacion-state-pattern-design.md`

## Global Constraints

- Todas las clases de estado viven en `...donaciones.dominio` — **sin crear subpaquetes**.
- Eliminar por completo `TipoEstadoDonacion`.
- Sin validación de transiciones entre estados.
- Sin cambios de API/DTOs/JPA en este plan.
- Commits frecuentes, mensajes en español (estilo del repo).

## File Structure

| Archivo | Responsabilidad |
|---------|-----------------|
| `.../dominio/EstadoDonacion.java` | Clase abstracta base: `fechaCambio`, `esAsignado()` default false |
| `.../dominio/EnDeposito.java` | Estado concreto |
| `.../dominio/Asignado.java` | Estado concreto; `esAsignado()` → true |
| `.../dominio/ListoParaEntregar.java` | Estado concreto |
| `.../dominio/EnTraslado.java` | Estado concreto |
| `.../dominio/Entregado.java` | Estado concreto |
| `.../dominio/EntregaFallida.java` | Estado concreto |
| `.../dominio/Vencido.java` | Estado concreto |
| `.../dominio/TipoEstadoDonacion.java` | **Eliminar** |
| `.../dominio/DonacionIndependiente.java` | Estado inicial `EnDeposito`; métodos `marcar*()` |
| `.../dominio/EstadoDonacionTest.java` (test) | `esAsignado()` por tipo |
| `.../dominio/DonacionIndependienteEstadoTest.java` (test) | Inicialización y `marcarAsignado()` |

Base path dominio:

`DonaTrack/servicio-donaciones-y-donantes/src/main/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/`

Base path tests:

`DonaTrack/servicio-donaciones-y-donantes/src/test/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/`

Comandos Maven: ejecutar desde `DonaTrack/servicio-donaciones-y-donantes/`.

---

### Task 1: Jerarquía base — `EstadoDonacion` abstracta + `Asignado` + `EnDeposito`

**Files:**
- Modify: `DonaTrack/servicio-donaciones-y-donantes/src/main/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/EstadoDonacion.java`
- Create: `DonaTrack/servicio-donaciones-y-donantes/src/main/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/Asignado.java`
- Create: `DonaTrack/servicio-donaciones-y-donantes/src/main/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/EnDeposito.java`
- Test: `DonaTrack/servicio-donaciones-y-donantes/src/test/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/EstadoDonacionTest.java`

**Interfaces:**
- Consumes: nada nuevo
- Produces:
  - `abstract class EstadoDonacion` con `EstadoDonacion(LocalDate fechaCambio)`, `getFechaCambio()`, `setFechaCambio(LocalDate)`, `boolean esAsignado()` default `false`
  - `class Asignado extends EstadoDonacion` — `Asignado(LocalDate)`, `esAsignado()` → `true`
  - `class EnDeposito extends EstadoDonacion` — `EnDeposito(LocalDate)`

- [ ] **Step 1: Write the failing test**

Crear `EstadoDonacionTest.java`:

```java
package com.donaciones.serviciodonacionesydonantes.donaciones.dominio;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class EstadoDonacionTest {

    private final LocalDate fecha = LocalDate.of(2026, 8, 15);

    @Test
    void asignado_esAsignado_retornaTrue() {
        assertTrue(new Asignado(fecha).esAsignado());
    }

    @Test
    void enDeposito_esAsignado_retornaFalse() {
        assertFalse(new EnDeposito(fecha).esAsignado());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

```bash
cd DonaTrack/servicio-donaciones-y-donantes
./mvnw test -Dtest=EstadoDonacionTest
```

Expected: FAIL (clases `Asignado` / `EnDeposito` no existen, o `EstadoDonacion` aún no es abstracta / sigue dependiendo del enum).

- [ ] **Step 3: Write minimal implementation**

Reemplazar el contenido de `EstadoDonacion.java` por:

```java
package com.donaciones.serviciodonacionesydonantes.donaciones.dominio;

import java.time.LocalDate;

public abstract class EstadoDonacion {
    private LocalDate fechaCambio;

    public EstadoDonacion(LocalDate fechaCambio) {
        this.fechaCambio = fechaCambio;
    }

    public LocalDate getFechaCambio() {
        return this.fechaCambio;
    }

    public void setFechaCambio(LocalDate fechaCambio) {
        this.fechaCambio = fechaCambio;
    }

    public boolean esAsignado() {
        return false;
    }
}
```

Crear `Asignado.java`:

```java
package com.donaciones.serviciodonacionesydonantes.donaciones.dominio;

import java.time.LocalDate;

public class Asignado extends EstadoDonacion {
    public Asignado(LocalDate fechaCambio) {
        super(fechaCambio);
    }

    @Override
    public boolean esAsignado() {
        return true;
    }
}
```

Crear `EnDeposito.java`:

```java
package com.donaciones.serviciodonacionesydonantes.donaciones.dominio;

import java.time.LocalDate;

public class EnDeposito extends EstadoDonacion {
    public EnDeposito(LocalDate fechaCambio) {
        super(fechaCambio);
    }
}
```

**Nota:** `DonacionIndependiente` y `TipoEstadoDonacion` aún referencian el modelo viejo; el proyecto puede no compilar completo hasta la Task 3. En esta task solo debe pasar `EstadoDonacionTest`. Si Maven compila todo el main sourceset y falla, aplicar temporalmente en `DonacionIndependiente` el cambio mínimo de la Task 3 (estado inicial `new EnDeposito(...)` y comentar/eliminar `cambiarEstado` que usa el enum) **solo lo necesario para compilar**, o completar Task 3 en el mismo ciclo si el build no permite tests parciales.

Preferencia: si `./mvnw test -Dtest=EstadoDonacionTest` no compila por `DonacionIndependiente`, ir directo a implementar también los stubs mínimos de las demás subclasses (Task 2 Step 3) y el cableado de Task 3 antes de re-correr tests — sin saltarse los tests escritos.

- [ ] **Step 4: Run test to verify it passes**

```bash
./mvnw test -Dtest=EstadoDonacionTest
```

Expected: PASS (o BUILD FAILURE por otras clases hasta Task 2/3; ver nota del Step 3).

- [ ] **Step 5: Commit**

```bash
git add \
  DonaTrack/servicio-donaciones-y-donantes/src/main/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/EstadoDonacion.java \
  DonaTrack/servicio-donaciones-y-donantes/src/main/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/Asignado.java \
  DonaTrack/servicio-donaciones-y-donantes/src/main/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/EnDeposito.java \
  DonaTrack/servicio-donaciones-y-donantes/src/test/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/EstadoDonacionTest.java
git commit -m "$(cat <<'EOF'
Introducir EstadoDonacion abstracta con Asignado y EnDeposito.

EOF
)"
```

Si el commit no compila solo, incluir en el mismo commit los archivos mínimos necesarios de Task 2/3 para que el árbol compile, y documentarlo en el mensaje.

---

### Task 2: Resto de estados concretos

**Files:**
- Create: `.../dominio/ListoParaEntregar.java`
- Create: `.../dominio/EnTraslado.java`
- Create: `.../dominio/Entregado.java`
- Create: `.../dominio/EntregaFallida.java`
- Create: `.../dominio/Vencido.java`
- Modify: `.../dominio/EstadoDonacionTest.java` (tests)

**Interfaces:**
- Consumes: `EstadoDonacion(LocalDate)`, `esAsignado()`
- Produces: clases `ListoParaEntregar`, `EnTraslado`, `Entregado`, `EntregaFallida`, `Vencido` — cada una con constructor `(LocalDate fechaCambio)` y sin override de `esAsignado`

- [ ] **Step 1: Extend the failing/pending tests**

Agregar a `EstadoDonacionTest`:

```java
@Test
void demasEstados_esAsignado_retornaFalse() {
    assertFalse(new ListoParaEntregar(fecha).esAsignado());
    assertFalse(new EnTraslado(fecha).esAsignado());
    assertFalse(new Entregado(fecha).esAsignado());
    assertFalse(new EntregaFallida(fecha).esAsignado());
    assertFalse(new Vencido(fecha).esAsignado());
}
```

- [ ] **Step 2: Run test to verify it fails**

```bash
./mvnw test -Dtest=EstadoDonacionTest#demasEstados_esAsignado_retornaFalse
```

Expected: FAIL (clases faltantes).

- [ ] **Step 3: Create the five concrete classes**

Cada archivo sigue el mismo patrón (ejemplo `ListoParaEntregar.java`):

```java
package com.donaciones.serviciodonacionesydonantes.donaciones.dominio;

import java.time.LocalDate;

public class ListoParaEntregar extends EstadoDonacion {
    public ListoParaEntregar(LocalDate fechaCambio) {
        super(fechaCambio);
    }
}
```

Repetir para `EnTraslado`, `Entregado`, `EntregaFallida`, `Vencido` (mismo cuerpo, distinto nombre de clase).

- [ ] **Step 4: Run tests to verify they pass**

```bash
./mvnw test -Dtest=EstadoDonacionTest
```

Expected: PASS (todos los casos de `esAsignado`).

- [ ] **Step 5: Commit**

```bash
git add \
  DonaTrack/servicio-donaciones-y-donantes/src/main/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/ListoParaEntregar.java \
  DonaTrack/servicio-donaciones-y-donantes/src/main/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/EnTraslado.java \
  DonaTrack/servicio-donaciones-y-donantes/src/main/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/Entregado.java \
  DonaTrack/servicio-donaciones-y-donantes/src/main/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/EntregaFallida.java \
  DonaTrack/servicio-donaciones-y-donantes/src/main/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/Vencido.java \
  DonaTrack/servicio-donaciones-y-donantes/src/test/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/EstadoDonacionTest.java
git commit -m "$(cat <<'EOF'
Completar subclasses concretas de EstadoDonacion.

EOF
)"
```

---

### Task 3: Cablear `DonacionIndependiente` y eliminar el enum

**Files:**
- Modify: `DonaTrack/servicio-donaciones-y-donantes/src/main/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/DonacionIndependiente.java`
- Delete: `DonaTrack/servicio-donaciones-y-donantes/src/main/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/TipoEstadoDonacion.java`
- Test: `DonaTrack/servicio-donaciones-y-donantes/src/test/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/DonacionIndependienteEstadoTest.java`

**Interfaces:**
- Consumes: constructores de `EnDeposito`, `Asignado`, `ListoParaEntregar`, `EnTraslado`, `Entregado`, `EntregaFallida`, `Vencido`
- Produces:
  - `EstadoDonacion marcarEnDeposito()`
  - `EstadoDonacion marcarAsignado()`
  - `EstadoDonacion marcarListoParaEntregar()`
  - `EstadoDonacion marcarEnTraslado()`
  - `EstadoDonacion marcarEntregado()`
  - `EstadoDonacion marcarEntregaFallida()`
  - `EstadoDonacion marcarVencido()`
  - privado `EstadoDonacion agregarEstado(EstadoDonacion nuevoEstado)`
  - Ya no existe `cambiarEstado(TipoEstadoDonacion)`

- [ ] **Step 1: Write the failing test**

Crear `DonacionIndependienteEstadoTest.java`:

```java
package com.donaciones.serviciodonacionesydonantes.donaciones.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;

import org.junit.jupiter.api.Test;

class DonacionIndependienteEstadoTest {

    private DonacionIndependiente nuevaDonacion() {
        return new DonacionIndependiente(
            1,
            new ArrayList<>(),
            null,
            null,
            LocalDate.of(2026, 8, 15),
            null,
            new ArrayList<>()
        );
    }

    @Test
    void alCrear_estadoActualEsEnDepositoYNoAsignado() {
        DonacionIndependiente donacion = nuevaDonacion();

        assertFalse(donacion.asignado());
        assertEquals(1, donacion.getHistorialEstados().size());
        assertInstanceOf(EnDeposito.class, donacion.getHistorialEstados().get(0));
    }

    @Test
    void marcarAsignado_agregaEstadoYAsignadoRetornaTrue() {
        DonacionIndependiente donacion = nuevaDonacion();

        EstadoDonacion agregado = donacion.marcarAsignado();

        assertInstanceOf(Asignado.class, agregado);
        assertTrue(donacion.asignado());
        assertEquals(2, donacion.getHistorialEstados().size());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

```bash
./mvnw test -Dtest=DonacionIndependienteEstadoTest
```

Expected: FAIL (aún usa `TipoEstadoDonacion` / no existe `marcarAsignado`).

- [ ] **Step 3: Update `DonacionIndependiente`**

En el constructor, reemplazar:

```java
this.historialEstados.add(new EstadoDonacion(this.fecha, TipoEstadoDonacion.EN_DEPOSITO));
```

por:

```java
this.historialEstados.add(new EnDeposito(this.fecha));
```

Eliminar el método `cambiarEstado(TipoEstadoDonacion nuevoEstado)` y agregar:

```java
private EstadoDonacion agregarEstado(EstadoDonacion nuevoEstado) {
    this.historialEstados.add(nuevoEstado);
    return nuevoEstado;
}

public EstadoDonacion marcarEnDeposito() {
    return agregarEstado(new EnDeposito(LocalDate.now()));
}

public EstadoDonacion marcarAsignado() {
    return agregarEstado(new Asignado(LocalDate.now()));
}

public EstadoDonacion marcarListoParaEntregar() {
    return agregarEstado(new ListoParaEntregar(LocalDate.now()));
}

public EstadoDonacion marcarEnTraslado() {
    return agregarEstado(new EnTraslado(LocalDate.now()));
}

public EstadoDonacion marcarEntregado() {
    return agregarEstado(new Entregado(LocalDate.now()));
}

public EstadoDonacion marcarEntregaFallida() {
    return agregarEstado(new EntregaFallida(LocalDate.now()));
}

public EstadoDonacion marcarVencido() {
    return agregarEstado(new Vencido(LocalDate.now()));
}
```

Quitar cualquier import de `TipoEstadoDonacion` (ya no hace falta; las subclasses están en el mismo paquete).

- [ ] **Step 4: Delete `TipoEstadoDonacion.java`**

```bash
rm DonaTrack/servicio-donaciones-y-donantes/src/main/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/TipoEstadoDonacion.java
```

Verificar que no queden referencias:

```bash
rg "TipoEstadoDonacion" DonaTrack/servicio-donaciones-y-donantes
```

Expected: sin coincidencias.

- [ ] **Step 5: Run tests to verify they pass**

```bash
./mvnw test -Dtest=EstadoDonacionTest,DonacionIndependienteEstadoTest
```

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add \
  DonaTrack/servicio-donaciones-y-donantes/src/main/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/DonacionIndependiente.java \
  DonaTrack/servicio-donaciones-y-donantes/src/test/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/DonacionIndependienteEstadoTest.java
git add -u DonaTrack/servicio-donaciones-y-donantes/src/main/java/com/donaciones/serviciodonacionesydonantes/donaciones/dominio/TipoEstadoDonacion.java
git commit -m "$(cat <<'EOF'
Reemplazar enum de estados por métodos marcar* en DonacionIndependiente.

EOF
)"
```

---

### Task 4: Verificación final del servicio

**Files:**
- Ninguno nuevo (solo verificación)

**Interfaces:**
- Consumes: entregables de Tasks 1–3
- Produces: confirmación de build verde

- [ ] **Step 1: Run full test suite of the service**

```bash
cd DonaTrack/servicio-donaciones-y-donantes
./mvnw test
```

Expected: BUILD SUCCESS (incluye `ServicioDonacionesYDonantesApplicationTests` y los nuevos unitarios).

- [ ] **Step 2: Confirm success criteria from the spec**

Checklist manual:

- [ ] No existe `TipoEstadoDonacion`
- [ ] Solo `Asignado.esAsignado()` retorna `true`
- [ ] Cambios de estado vía `marcar*()`, sin enum
- [ ] Todas las clases de estado están en `donaciones/dominio/` (sin subpaquetes)

- [ ] **Step 3: Commit only if Step 1 left uncommitted fixes**

Si hubo fixes menores para compilar:

```bash
git add -u DonaTrack/servicio-donaciones-y-donantes
git commit -m "$(cat <<'EOF'
Ajustes finales tras migrar estados de donación al patrón State.

EOF
)"
```

Si no hay cambios, no crear commit vacío.

---

## Spec coverage (self-review)

| Requisito del spec | Task |
|--------------------|------|
| `EstadoDonacion` abstracta + `fechaCambio` + `esAsignado` default false | Task 1 |
| Subclass `Asignado` retorna true | Task 1 |
| Demás subclasses (7 en total) | Task 1 + 2 |
| Todo en paquete `dominio` sin subpaquetes | Tasks 1–3 |
| Eliminar enum | Task 3 |
| Estado inicial `EnDeposito` | Task 3 |
| Métodos `marcar*` + helper `agregarEstado` | Task 3 |
| Sin validación de transiciones | Task 3 (no se agrega) |
| Tests `esAsignado` / inicialización / `marcarAsignado` | Tasks 1–3 |
| Fuera de alcance API/JPA/transiciones | No hay tasks para eso |

## Type consistency

- Constructores de estados: todos `(LocalDate fechaCambio)`
- `esAsignado(): boolean` — sin parámetros
- Métodos `marcar*(): EstadoDonacion`
- Helper: `agregarEstado(EstadoDonacion): EstadoDonacion`
