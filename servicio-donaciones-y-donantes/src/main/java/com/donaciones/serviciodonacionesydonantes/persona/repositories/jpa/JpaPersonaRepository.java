package com.donaciones.serviciodonacionesydonantes.persona.repositories.jpa;

import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoContacto;
import com.donaciones.serviciodonacionesydonantes.persona.repositories.PersonaRepository;

@Repository
public class JpaPersonaRepository extends JpaBasePersonaRepository<Persona> implements PersonaRepository {

    public JpaPersonaRepository() {
        super(Persona.class);
    }

    @Override
    public Optional<Persona> buscarPorEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        return em.createQuery("select distinct p from Persona p join p.contactos c"
                        + " where c.tipo = :tipo and lower(c.detalle) = lower(:email)", Persona.class)
                .setParameter("tipo", TipoContacto.MAIL)
                .setParameter("email", email)
                .getResultList().stream().findFirst();
    }

    @Override
    public Optional<Persona> buscarPorIdUsuario(String idUsuario) {
        if (idUsuario == null) {
            return Optional.empty();
        }
        return em.createQuery("select p from Persona p where p.idUsuario = :idUsuario", Persona.class)
                .setParameter("idUsuario", idUsuario)
                .getResultList().stream().findFirst();
    }
}
