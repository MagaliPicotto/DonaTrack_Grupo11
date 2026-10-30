package com.donaciones.serviciodonacionesydonantes.categoria.repositories.jpa;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.donaciones.serviciodonacionesydonantes.categoria.models.Categoria;
import com.donaciones.serviciodonacionesydonantes.categoria.repositories.CategoriaRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
@Transactional(readOnly = true)
public class JpaCategoriaRepository implements CategoriaRepository {

    @PersistenceContext
    private EntityManager em;

    @Override
    @Transactional
    public Categoria guardar(Categoria categoria) {
        if (categoria.getId() == null) {
            em.persist(categoria);
            return categoria;
        }
        return em.merge(categoria);
    }

    @Override
    public Optional<Categoria> buscarPorId(Integer id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(em.find(Categoria.class, id));
    }

    @Override
    public List<Categoria> buscarTodas() {
        return em.createQuery("select c from Categoria c order by c.id", Categoria.class).getResultList();
    }

    @Override
    public Optional<Categoria> buscarPorNombre(String nombre) {
        if (nombre == null) {
            return Optional.empty();
        }
        return em.createQuery("select c from Categoria c where lower(c.nombre) = lower(:nombre)", Categoria.class)
                .setParameter("nombre", nombre)
                .getResultList().stream().findFirst();
    }

    @Override
    public boolean existePorNombre(String nombre) {
        if (nombre == null) {
            return false;
        }
        Long cantidad = em.createQuery(
                        "select count(c) from Categoria c where lower(c.nombre) = lower(:nombre)", Long.class)
                .setParameter("nombre", nombre)
                .getSingleResult();
        return cantidad > 0;
    }
}
