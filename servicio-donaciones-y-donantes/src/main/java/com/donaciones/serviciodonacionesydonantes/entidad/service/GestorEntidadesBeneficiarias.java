package com.donaciones.serviciodonacionesydonantes.entidad.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.repositories.EntidadBeneficiariaRepository;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;

@Service
public class GestorEntidadesBeneficiarias {
    private final EntidadBeneficiariaRepository entidadRepository;

    // TEMPORAL: las necesidades todavía no se persisten (Necesidad no es entidad JPA), así que las entidades que
    // vienen de la base llegan sin ellas. Se guardan acá por id y se reinyectan en cada lectura; la lista es la
    // misma instancia, por lo que entidad.agregarNecesidad(...) sigue funcionando. Se borra cuando se persistan.
    private final Map<UUID, List<Necesidad>> necesidadesPorEntidad = new ConcurrentHashMap<>();

    public GestorEntidadesBeneficiarias(EntidadBeneficiariaRepository entidadRepository) {
        this.entidadRepository = entidadRepository;
    }

    public List<EntidadBeneficiaria> getEntidadesBeneficiarias() {
        return entidadRepository.buscarTodas().stream().map(this::conNecesidades).toList();
    }

    /** Da de alta la entidad y le asigna su id. El CUIT no puede repetirse. */
    public synchronized EntidadBeneficiaria crear(EntidadBeneficiaria entidad) {
        validarDocumentoDisponible(cuitDe(entidad), null);

        entidad.setId(UUID.randomUUID());
        necesidadesPorEntidad.put(entidad.getId(), new CopyOnWriteArrayList<>(entidad.getNecesidades()));
        return conNecesidades(entidadRepository.guardar(entidad));
    }

    /** Persiste los cambios de una entidad ya existente (por ejemplo, tras modificar su persona jurídica). */
    public EntidadBeneficiaria guardar(EntidadBeneficiaria entidad) {
        return conNecesidades(entidadRepository.guardar(entidad));
    }

    public EntidadBeneficiaria obtenerPorId(UUID id) {
        return entidadRepository.buscarPorId(id)
            .map(this::conNecesidades)
            .orElseThrow(() -> new NoEncontradoException("No existe la entidad beneficiaria con id " + id));
    }

    /** Falla con 409 si otra entidad (distinta de {@code idExcluido}, si se informa) ya usa ese CUIT. */
    public void validarDocumentoDisponible(String documento, UUID idExcluido) {
        if (entidadRepository.existePorCuit(documento, idExcluido)) {
            throw new ConflictoException("Ya existe una entidad beneficiaria con el documento " + documento);
        }
    }

    /** Elimina la entidad; sus necesidades quedan desactivadas (conservan su historial). */
    public void eliminar(UUID id) {
        EntidadBeneficiaria entidad = obtenerPorId(id);
        entidad.getNecesidades().forEach(Necesidad::desactivar);
        entidadRepository.eliminar(entidad);
    }

    public List<EntidadBeneficiaria> obtenerConNecesidadesInsatisfechas() {
        List<EntidadBeneficiaria> entidadesConNecesidadesInsatisfechas = new ArrayList<>();

        for (EntidadBeneficiaria entidad : getEntidadesBeneficiarias()) {
            if (!entidad.obtenerNecesidadesInsatisfechas().isEmpty()) {
                entidadesConNecesidadesInsatisfechas.add(entidad);
            }
        }

        return entidadesConNecesidadesInsatisfechas;
    }

    public List<DonacionIndependiente> obtenerDonacionesAsignadas(UUID id, List<Asignacion> asignaciones) {
        EntidadBeneficiaria entidad = obtenerPorId(id);

        return asignaciones.stream()
            .filter(asignacion -> asignacion.getEntidad().equals(entidad))
            .map(Asignacion::getDonacion)
            .toList();
    }

    private EntidadBeneficiaria conNecesidades(EntidadBeneficiaria entidad) {
        entidad.setNecesidades(necesidadesPorEntidad.computeIfAbsent(entidad.getId(), k -> new CopyOnWriteArrayList<>()));
        return entidad;
    }

    private String cuitDe(EntidadBeneficiaria entidad) {
        return entidad.getPersonaJuridica().getDocumento().getDetalle();
    }
}
