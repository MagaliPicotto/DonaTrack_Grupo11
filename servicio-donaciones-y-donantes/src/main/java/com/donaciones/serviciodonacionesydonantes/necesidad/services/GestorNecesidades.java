package com.donaciones.serviciodonacionesydonantes.necesidad.services;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.services.GestorCategoria;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.ModificarNecesidadExtraordinariaDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.ModificarNecesidadRecurrenteDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadExtraordinariaDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadRecurrenteDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadExtraordinaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadRecurrente;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.PeriodoNecesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.repositories.NecesidadRepository;

/**
 * Las necesidades salen de la base ya desligadas de la sesión: cada cambio hay que volver a guardarlo
 * con {@link NecesidadRepository#guardar} y seguir usando la instancia que devuelve.
 */
@Service
public class GestorNecesidades {
    private static final Logger log = LoggerFactory.getLogger(GestorNecesidades.class);

    private final NecesidadRepository necesidadRepository;
    private final GestorEntidadesBeneficiarias gestorEntidades;
    private final GestorCategoria gestorCategoria;
    private final GestorAsignacion gestorAsignacion;

    public GestorNecesidades(
        GestorEntidadesBeneficiarias gestorEntidades,
        GestorCategoria gestorCategoria,
        GestorAsignacion gestorAsignacion,
        NecesidadRepository necesidadRepository
    ) {
        this.gestorEntidades = gestorEntidades;
        this.gestorCategoria = gestorCategoria;
        this.gestorAsignacion = gestorAsignacion;
        this.necesidadRepository = necesidadRepository;
    }

    /** Crea la necesidad (recurrente o extraordinaria según el DTO) para la entidad y la guarda. */
    public Necesidad crearNecesidad(NecesidadDto dto, UUID idEntidad) {
        EntidadBeneficiaria entidad = this.gestorEntidades.obtenerPorId(idEntidad);
        if (entidad.estaDadaDeBaja()) {
            throw new ConflictoException("La entidad beneficiaria " + idEntidad + " está dada de baja.");
        }
        Subcategoria subcategoria = buscarSubcategoria(dto.subcategoria());
        UUID id = UUID.randomUUID();

        Necesidad necesidad;
        if (dto instanceof NecesidadRecurrenteDto recurrente) {
            necesidad = new NecesidadRecurrente(
                id,
                subcategoria,
                recurrente.descripcion(),
                recurrente.tipoPeriodo(),
                inicioPrimerPeriodo(recurrente.inicioPeriodo()),
                recurrente.cantidadSolicitada(),
                this.gestorAsignacion
            );
        } else if (dto instanceof NecesidadExtraordinariaDto extraordinaria) {
            necesidad = new NecesidadExtraordinaria(
                id,
                subcategoria,
                extraordinaria.descripcion(),
                extraordinaria.cantidadSolicitada(),
                extraordinaria.situacion(),
                this.gestorAsignacion
            );
        } else {
            throw new SolicitudInvalidaException("Tipo de necesidad no soportado");
        }

        entidad.agregarNecesidad(necesidad);
        Necesidad guardada = this.necesidadRepository.guardar(necesidad);
        log.info("Necesidad creada: id={}, entidad={}, tipo={}", id, idEntidad, necesidad.getClass().getSimpleName());
        return guardada;
    }

    /** Modifica descripción, cantidad y (opcionalmente) tipo de período de una recurrente. */
    public Necesidad modificarNecesidad(ModificarNecesidadRecurrenteDto dto) {
        NecesidadRecurrente recurrente = obtenerRecurrente(dto.id());

        // La cantidad se valida primero: si falla, no queda nada a medio modificar.
        recurrente.setCantidadSolicitada(dto.cantidadSolicitada());
        recurrente.setDescripcion(dto.descripcion());
        if (dto.tipoPeriodo() != null && dto.tipoPeriodo() != recurrente.getTipoPeriodo()) {
            recurrente.cambiarTipoPeriodo(dto.tipoPeriodo());
        }
        return this.necesidadRepository.guardar(recurrente);
    }

    /** Modifica descripción y cantidad de una extraordinaria. */
    public Necesidad modificarNecesidad(ModificarNecesidadExtraordinariaDto dto) {
        Necesidad necesidad = obtenerNecesidad(dto.id());
        if (!(necesidad instanceof NecesidadExtraordinaria extraordinaria)) {
            throw new SolicitudInvalidaException("La necesidad con id " + dto.id() + " no es extraordinaria");
        }

        extraordinaria.setCantidadSolicitada(dto.cantidadSolicitada());
        extraordinaria.setDescripcion(dto.descripcion());
        return this.necesidadRepository.guardar(extraordinaria);
    }

    /** Borrado lógico: la necesidad queda inactiva y conserva su historial. Se puede reactivar. */
    public void eliminarNecesidad(UUID id) {
        Necesidad necesidad = obtenerNecesidad(id);
        necesidad.desactivar();
        this.necesidadRepository.guardar(necesidad);
        log.info("Necesidad finalizada (desactivada): id={}", id);
    }

    public void reactivarNecesidad(UUID id) {
        Necesidad necesidad = obtenerNecesidad(id);
        necesidad.reactivar();
        this.necesidadRepository.guardar(necesidad);
        log.info("Necesidad reactivada: id={}", id);
    }

    public Necesidad obtenerNecesidad(UUID id) {
        Necesidad necesidad = this.necesidadRepository.buscarPorId(id)
            .orElseThrow(() -> new NoEncontradoException("No existe la necesidad con id " + id));
        return verificarPeriodo(necesidad);
    }

    public List<Necesidad> listarNecesidades(Boolean activa, Boolean satisfecha) {
        return filtrar(this.necesidadRepository.buscarTodas(), activa, satisfecha);
    }

    public List<Necesidad> listarNecesidadesDeEntidad(UUID idEntidad, Boolean activa, Boolean satisfecha) {
        // Se pide la entidad para que una inexistente dé 404 en vez de una lista vacía.
        this.gestorEntidades.obtenerPorId(idEntidad);
        return filtrar(this.necesidadRepository.buscarPorEntidad(idEntidad), activa, satisfecha);
    }

    /**
     * Necesidades vigentes (activas y sin cubrir) de cada entidad, con una sola consulta para traer las necesidades de
     * todas (antes: buscar la entidad y sus necesidades, una entidad por vez). Las entidades sin vigentes valen 0.
     */
    public java.util.Map<UUID, Long> contarVigentesPorEntidad(Collection<UUID> idsEntidades) {
        java.util.Map<UUID, Long> porEntidad = new java.util.HashMap<>();
        if (idsEntidades == null || idsEntidades.isEmpty()) {
            return porEntidad;
        }
        for (Necesidad necesidad : filtrar(this.necesidadRepository.buscarPorEntidades(idsEntidades), true, false)) {
            if (necesidad.entidadBeneficiaria() != null) {
                porEntidad.merge(necesidad.entidadBeneficiaria().getId(), 1L, Long::sum);
            }
        }
        return porEntidad;
    }

    /** Períodos ya cerrados de una recurrente (el actual no está incluido). */
    public List<PeriodoNecesidad> obtenerHistorialPeriodos(UUID id) {
        return List.copyOf(obtenerRecurrente(id).getHistorialPeriodos());
    }

    public List<Necesidad> getNecesidades() {
        return this.necesidadRepository.buscarTodas();
    }

    /** Lo que corre el job: cierra los períodos vencidos de las recurrentes y guarda las que cambiaron. */
    public void finalizarPeriodosVencidos() {
        List<NecesidadRecurrente> recurrentes = this.necesidadRepository.buscarRecurrentes();
        int cerrados = 0;
        for (NecesidadRecurrente recurrente : recurrentes) {
            PeriodoNecesidad antes = recurrente.getPeriodoActual();
            verificarPeriodo(recurrente);
            if (recurrente.getPeriodoActual() != antes) {
                cerrados++;
                log.debug("Período cerrado de la necesidad {}", recurrente.getId());
            }
        }
        log.info("Períodos de necesidades verificados: {} recurrentes revisadas, {} con período cerrado",
            recurrentes.size(), cerrados);
    }

    // Helpers

    private NecesidadRecurrente obtenerRecurrente(UUID id) {
        Necesidad necesidad = obtenerNecesidad(id);
        if (!(necesidad instanceof NecesidadRecurrente recurrente)) {
            throw new SolicitudInvalidaException("La necesidad con id " + id + " no es recurrente");
        }
        return recurrente;
    }

    private Subcategoria buscarSubcategoria(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new SolicitudInvalidaException("No existe la subcategoría: " + nombre);
        }
        try {
            return this.gestorCategoria.buscarSubcategoriaPorNombre(nombre);
        } catch (IllegalArgumentException e) {
            throw new SolicitudInvalidaException("No existe la subcategoría: " + nombre);
        }
    }

    // Si no se manda inicio, el primer período arranca hoy; no se aceptan fechas pasadas.
    private LocalDate inicioPrimerPeriodo(LocalDate inicio) {
        LocalDate hoy = LocalDate.now();
        if (inicio == null) {
            return hoy;
        }
        if (inicio.isBefore(hoy)) {
            throw new SolicitudInvalidaException("El inicio del período (" + inicio + ") no puede ser anterior a hoy");
        }
        return inicio;
    }

    // Verificación "al usar la necesidad": evita mostrar un período vencido entre corridas del job.
    // Si el período cambió, se guarda y se devuelve la instancia guardada.
    private Necesidad verificarPeriodo(Necesidad necesidad) {
        if (necesidad instanceof NecesidadRecurrente recurrente) {
            PeriodoNecesidad antes = recurrente.getPeriodoActual();
            recurrente.verificarFinPeriodo();
            if (recurrente.getPeriodoActual() != antes) {
                return this.necesidadRepository.guardar(recurrente);
            }
        }
        return necesidad;
    }

    private List<Necesidad> filtrar(Collection<? extends Necesidad> origen, Boolean activa, Boolean satisfecha) {
        return origen.stream()
            .map(this::verificarPeriodo)
            .filter(n -> activa == null || n.isActiva() == activa)
            .filter(n -> satisfecha == null || n.estaSatisfecha() == satisfecha)
            .toList();
    }
}
