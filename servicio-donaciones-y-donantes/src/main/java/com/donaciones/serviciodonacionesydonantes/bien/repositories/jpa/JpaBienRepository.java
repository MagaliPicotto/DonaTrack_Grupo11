package com.donaciones.serviciodonacionesydonantes.bien.repositories.jpa;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.donaciones.serviciodonacionesydonantes.bien.models.Bien;
import com.donaciones.serviciodonacionesydonantes.bien.repositories.BienRepository;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
@Transactional(readOnly = true)
public class JpaBienRepository implements BienRepository {

    @PersistenceContext
    private EntityManager em;

    @Override
    @Transactional
    public Bien guardar(Bien bien) {
        reengancharSubcategoria(bien);
        if (bien.getId() == null) {
            em.persist(bien);
            return bien;
        }
        return em.merge(bien);
    }

    /** La subcategoría no se crea en cascada: si ya tiene id, se usa la fila existente. */
    private void reengancharSubcategoria(Bien bien) {
        Subcategoria subcategoria = bien.getSubCategoria();
        if (subcategoria == null || subcategoria.getId() == null || em.contains(subcategoria)) {
            return;
        }
        // find y no getReference: el proxy de getReference no se puede leer al armar la respuesta (sin sesión).
        bien.setSubCategoria(em.find(Subcategoria.class, subcategoria.getId()));
    }

    @Override
    public Optional<Bien> buscarPorId(UUID id) {
        if (id == null) {
            return Optional.empty();
        }
        return em.createQuery("select b from Bien b where b.id = :id", Bien.class)
                .setParameter("id", id)
                .getResultList().stream().findFirst();
    }

    @Override
    public List<Bien> buscarTodas() {
        return em.createQuery("select b from Bien b order by b.id", Bien.class).getResultList();
    }
}
