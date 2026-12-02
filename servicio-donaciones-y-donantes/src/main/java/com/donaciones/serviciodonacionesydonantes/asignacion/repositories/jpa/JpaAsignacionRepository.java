package com.donaciones.serviciodonacionesydonantes.asignacion.repositories.jpa;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionRepository;
import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
@Transactional(readOnly = true)
public class JpaAsignacionRepository implements AsignacionRepository {

    private static final String CON_ASOCIACIONES =
            "select distinct a from Asignacion a"
                    + " join fetch a.donacion d"
                    + " join fetch d.donacion"
                    + " join fetch a.necesidad n"
                    + " join fetch n.entidad e"
                    + " join fetch e.personaJuridica";

    @PersistenceContext
    private EntityManager em;

    private final ObjectProvider<GestorAsignacion> gestorAsignacion;

    public JpaAsignacionRepository(ObjectProvider<GestorAsignacion> gestorAsignacion) {
        this.gestorAsignacion = gestorAsignacion;
    }

    @Override
    @Transactional
    public Asignacion guardar(Asignacion asignacion) {
        reenganchar(asignacion);
        if (asignacion.getId() == null) {
            em.persist(asignacion);
            return enganchar(asignacion);
        }
        return enganchar(em.merge(asignacion));
    }

    @Override
    public List<Asignacion> listar() {
        return em.createQuery(CON_ASOCIACIONES + " order by a.id", Asignacion.class)
                .getResultList().stream().map(this::enganchar).toList();
    }

    @Override
    public Optional<Asignacion> buscarPorDonacion(UUID idDonacion) {
        if (idDonacion == null) {
            return Optional.empty();
        }
        return em.createQuery(CON_ASOCIACIONES + " where d.id = :id", Asignacion.class)
                .setParameter("id", idDonacion)
                .getResultList().stream().findFirst()
                .map(this::enganchar);
    }

    @Override
    public List<Asignacion> buscarPorDonaciones(java.util.Collection<UUID> idsDonaciones) {
        if (idsDonaciones == null || idsDonaciones.isEmpty()) {
            return List.of();
        }
        return em.createQuery(CON_ASOCIACIONES + " where d.id in :ids", Asignacion.class)
                .setParameter("ids", idsDonaciones)
                .getResultList().stream().map(this::enganchar).toList();
    }

    @Override
    public List<Asignacion> listarPorNecesidad(UUID idNecesidad) {
        if (idNecesidad == null) {
            return List.of();
        }
        return em.createQuery(CON_ASOCIACIONES + " where n.id = :id order by a.fecha", Asignacion.class)
                .setParameter("id", idNecesidad)
                .getResultList().stream().map(this::enganchar).toList();
    }

    @Override
    public int contarPorEntidadDesde(UUID idEntidad, LocalDateTime desde) {
        if (idEntidad == null) {
            return 0;
        }
        // El filtro por fecha se agrega solo si hay fecha: con ":desde is null" y desde == null,
        // Postgres no puede inferir el tipo del parámetro y la consulta falla.
        String jpql = "select count(a) from Asignacion a where a.necesidad.entidad.id = :id"
                + (desde == null ? "" : " and a.fecha > :desde");
        var consulta = em.createQuery(jpql, Long.class).setParameter("id", idEntidad);
        if (desde != null) {
            consulta.setParameter("desde", desde);
        }
        return consulta.getSingleResult().intValue();
    }

    private void reenganchar(Asignacion asignacion) {
        DonacionIndependiente donacion = asignacion.getDonacion();
        Necesidad necesidad = asignacion.getNecesidad();
        if (donacion != null && donacion.getId() != null && !em.contains(donacion)) {
            donacion = em.find(DonacionIndependiente.class, donacion.getId()); // find y no getReference: el proxy no se puede leer ni castear a la subclase sin sesión
        }
        if (necesidad != null && necesidad.getId() != null && !em.contains(necesidad)) {
            necesidad = em.find(Necesidad.class, necesidad.getId()); // find y no getReference: el proxy no se puede leer ni castear a la subclase sin sesión
        }
        asignacion.reengancharReferencias(donacion, necesidad);
    }

    private Asignacion enganchar(Asignacion asignacion) {
        if (asignacion.getNecesidad() != null) {
            asignacion.getNecesidad().vincularGestorAsignacion(gestorAsignacion.getIfAvailable());
        }
        if (asignacion.getDonacion() != null) {
            asignacion.getDonacion().getBienes().size();
        }
        return asignacion;
    }
}
