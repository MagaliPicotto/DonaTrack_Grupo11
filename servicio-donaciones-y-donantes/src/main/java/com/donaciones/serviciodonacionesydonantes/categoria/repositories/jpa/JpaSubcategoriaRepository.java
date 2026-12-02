package com.donaciones.serviciodonacionesydonantes.categoria.repositories.jpa;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.donaciones.serviciodonacionesydonantes.categoria.models.Categoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.repositories.SubcategoriaRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
@Transactional(readOnly = true)
public class JpaSubcategoriaRepository implements SubcategoriaRepository {

    @PersistenceContext
    private EntityManager em;

    @Override
    @Transactional
    public Subcategoria guardar(Subcategoria subcategoria) {
        resolverCategoria(subcategoria);
        if (subcategoria.getId() == null) {
            em.persist(subcategoria);
            return subcategoria;
        }
        return em.merge(subcategoria);
    }

    /** La categoría ya viene con id. Si quedó fuera de la sesión, se reengancha sin volver a buscarla. */
    private void resolverCategoria(Subcategoria subcategoria) {
        Categoria categoria = subcategoria.entidadCategoria();
        if (categoria == null || categoria.getId() == null) {
            throw new IllegalArgumentException("La subcategoría debe indicar una categoría existente");
        }
        if (!em.contains(categoria)) {
            // find y no getReference: el proxy de getReference no se puede leer al armar la respuesta (sin sesión).
            subcategoria.asignarCategoria(em.find(Categoria.class, categoria.getId()));
        }
    }

    @Override
    public Optional<Subcategoria> buscarPorId(Integer id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(em.find(Subcategoria.class, id));
    }

    @Override
    public Optional<Subcategoria> buscarPorNombre(String nombre) {
        if (nombre == null) {
            return Optional.empty();
        }
        return em.createQuery(
                        "select s from Subcategoria s where lower(s.nombre) = lower(:nombre)", Subcategoria.class)
                .setParameter("nombre", nombre)
                .getResultList().stream().findFirst();
    }

    @Override
    public List<Subcategoria> listarTodas() {
        // join fetch: la categoría viene en la misma consulta (no una por subcategoría al armar la respuesta).
        return em.createQuery(
                "select s from Subcategoria s join fetch s.categoria c order by lower(c.nombre), lower(s.nombre)",
                Subcategoria.class)
            .getResultList();
    }

    @Override
    public List<Subcategoria> listarPorCategoria(String nombreCategoria) {
        if (nombreCategoria == null) {
            return List.of();
        }
        return em.createQuery(
                        "select s from Subcategoria s"
                                + " where lower(s.categoria.nombre) = lower(:nombre)"
                                + " order by s.id",
                        Subcategoria.class)
                .setParameter("nombre", nombreCategoria)
                .getResultList();
    }
}
