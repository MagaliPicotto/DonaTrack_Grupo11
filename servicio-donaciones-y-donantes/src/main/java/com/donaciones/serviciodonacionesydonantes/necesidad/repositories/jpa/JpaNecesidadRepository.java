package com.donaciones.serviciodonacionesydonantes.necesidad.repositories.jpa;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadRecurrente;
import com.donaciones.serviciodonacionesydonantes.necesidad.repositories.NecesidadRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
@Transactional(readOnly = true)
public class JpaNecesidadRepository implements NecesidadRepository {

    @PersistenceContext
    private EntityManager em;

    // Por ObjectProvider y no por constructor directo: GestorAsignacion depende (a través de las
    // entidades) de quien use este repositorio, y así no se arma un ciclo al crear los beans.
    private final ObjectProvider<GestorAsignacion> gestorAsignacion;

    public JpaNecesidadRepository(ObjectProvider<GestorAsignacion> gestorAsignacion) {
        this.gestorAsignacion = gestorAsignacion;
    }

    @Override
    @Transactional
    public Necesidad guardar(Necesidad necesidad) {
        if (necesidad.entidadBeneficiaria() == null || necesidad.entidadBeneficiaria().getId() == null) {
            throw new IllegalArgumentException("La necesidad debe indicar una entidad beneficiaria existente");
        }
        // Deja en las columnas lo cubierto hasta ahora (con el gestor que traía la instancia del dominio).
        necesidad.sincronizarCobertura();
        // merge y no persist: el id de la necesidad se asigna en el dominio (UUID), no al insertar.
        return enganchar(em.merge(necesidad));
    }

    @Override
    public Optional<Necesidad> buscarPorId(UUID id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(em.find(Necesidad.class, id)).map(this::enganchar);
    }

    @Override
    public List<Necesidad> buscarTodas() {
        return em.createQuery("select n from Necesidad n order by n.id", Necesidad.class)
                .getResultList().stream().map(this::enganchar).toList();
    }

    @Override
    public List<Necesidad> buscarPorEntidades(java.util.Collection<UUID> idsEntidades) {
        if (idsEntidades == null || idsEntidades.isEmpty()) {
            return List.of();
        }
        return em.createQuery("select n from Necesidad n where n.entidad.id in :ids order by n.id", Necesidad.class)
                .setParameter("ids", idsEntidades)
                .getResultList().stream().map(this::enganchar).toList();
    }

    @Override
    public List<Necesidad> buscarPorEntidad(UUID idEntidad) {
        if (idEntidad == null) {
            return List.of();
        }
        return em.createQuery("select n from Necesidad n where n.entidad.id = :idEntidad order by n.id",
                        Necesidad.class)
                .setParameter("idEntidad", idEntidad)
                .getResultList().stream().map(this::enganchar).toList();
    }

    @Override
    public List<NecesidadRecurrente> buscarRecurrentes() {
        return em.createQuery("select n from NecesidadRecurrente n order by n.id", NecesidadRecurrente.class)
                .getResultList().stream().map(this::enganchar).toList();
    }

    /** El gestor de asignaciones no viaja en la fila: se lo vuelve a poner a lo que sale de la base. */
    private <T extends Necesidad> T enganchar(T necesidad) {
        necesidad.vincularGestorAsignacion(this.gestorAsignacion.getIfAvailable());
        return necesidad;
    }
}
