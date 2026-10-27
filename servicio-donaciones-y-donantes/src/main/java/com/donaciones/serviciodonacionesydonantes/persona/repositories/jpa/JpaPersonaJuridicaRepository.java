package com.donaciones.serviciodonacionesydonantes.persona.repositories.jpa;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.repositories.PersonaJuridicaRepository;

@Repository
public class JpaPersonaJuridicaRepository extends JpaBasePersonaRepository<PersonaJuridica> implements PersonaJuridicaRepository {

    public JpaPersonaJuridicaRepository() {
        super(PersonaJuridica.class);
    }

    @Override
    public List<PersonaJuridica> buscarPorRazonSocial(String razonSocial) {
        if (razonSocial == null) {
            return List.of();
        }
        return em.createQuery("select p from PersonaJuridica p where lower(p.razonSocial) = lower(:razonSocial) order by p.id",
                        PersonaJuridica.class)
                .setParameter("razonSocial", razonSocial)
                .getResultList();
    }
}
