package com.donaciones.serviciodonacionesydonantes.persona.repositories.jpa;

import org.springframework.stereotype.Repository;

import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.repositories.PersonaHumanaRepository;

@Repository
public class JpaPersonaHumanaRepository extends JpaBasePersonaRepository<PersonaHumana> implements PersonaHumanaRepository {

    public JpaPersonaHumanaRepository() {
        super(PersonaHumana.class);
    }
}
