package com.donaciones.serviciodonacionesydonantes.asignacion.repositories.jpa;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionPosible;
import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionPosibleRepository;
import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
@Transactional(readOnly = true)
public class JpaAsignacionPosibleRepository implements AsignacionPosibleRepository {

    private static final String CON_ASOCIACIONES =
            "select distinct p from AsignacionPosible p"
                    + " join fetch p.donacion d"
                    + " join fetch d.donacion"
                    + " join fetch p.necesidad n"
                    + " join fetch n.entidad e"
                    + " join fetch e.personaJuridica";

    @PersistenceContext
    private EntityManager em;

    private final ObjectProvider<GestorAsignacion> gestorAsignacion;

    public JpaAsignacionPosibleRepository(ObjectProvider<GestorAsignacion> gestorAsignacion) {
        this.gestorAsignacion = gestorAsignacion;
    }

    @Override
    @Transactional
    public AsignacionPosible guardar(AsignacionPosible posible) {
        reenganchar(posible);
        if (posible.getId() == null) {
            em.persist(posible);
            return enganchar(posible);
        }
        return enganchar(em.merge(posible));
    }

    @Override
    public List<AsignacionPosible> listarPorDonacion(UUID idDonacion) {
        if (idDonacion == null) {
            return List.of();
        }
        return em.createQuery(CON_ASOCIACIONES + " where d.id = :id order by p.id", AsignacionPosible.class)
                .setParameter("id", idDonacion)
                .getResultList().stream().map(this::enganchar).toList();
    }

    @Override
    public boolean hayPorDonacion(UUID idDonacion) {
        if (idDonacion == null) {
            return false;
        }
        Long cantidad = em.createQuery(
                        "select count(p) from AsignacionPosible p where p.donacion.id = :id", Long.class)
                .setParameter("id", idDonacion)
                .getSingleResult();
        return cantidad > 0;
    }

    @Override
    @Transactional
    public void eliminarPorDonacion(UUID idDonacion) {
        if (idDonacion == null) {
            return;
        }
        em.createQuery("delete from AsignacionPosible p where p.donacion.id = :id")
                .setParameter("id", idDonacion)
                .executeUpdate();
    }

    private void reenganchar(AsignacionPosible posible) {
        DonacionIndependiente donacion = posible.getDonacion();
        Necesidad necesidad = posible.getNecesidad();
        if (donacion != null && donacion.getId() != null && !em.contains(donacion)) {
            donacion = em.getReference(DonacionIndependiente.class, donacion.getId());
        }
        if (necesidad != null && necesidad.getId() != null && !em.contains(necesidad)) {
            necesidad = em.getReference(Necesidad.class, necesidad.getId());
        }
        posible.reengancharReferencias(donacion, necesidad);
    }

    private AsignacionPosible enganchar(AsignacionPosible posible) {
        if (posible.getNecesidad() != null) {
            posible.getNecesidad().vincularGestorAsignacion(gestorAsignacion.getIfAvailable());
        }
        return posible;
    }
}
