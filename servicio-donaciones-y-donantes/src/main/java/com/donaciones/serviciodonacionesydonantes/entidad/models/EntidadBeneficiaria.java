package com.donaciones.serviciodonacionesydonantes.entidad.models;

import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;

public class EntidadBeneficiaria {
    private UUID id;
    private PersonaJuridica personaJuridica;
    private List<Necesidad> necesidades;

    public EntidadBeneficiaria(PersonaJuridica personaJuridica, List<Necesidad> necesidades) {
        this.id = UUID.randomUUID();
        this.personaJuridica = personaJuridica;
        this.necesidades = necesidades != null ? necesidades : new ArrayList<>();
    }

    public UUID getId() {
        return this.id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public PersonaJuridica getPersonaJuridica() {
        return this.personaJuridica;
    }

    public void setPersonaJuridica(PersonaJuridica personaJuridica) {
        this.personaJuridica = personaJuridica;
    }

    public List<Necesidad> getNecesidades() {
        return this.necesidades;
    }

    public void setNecesidades(List<Necesidad> necesidades) {
        this.necesidades = necesidades;
    }

    public void agregarNecesidad(Necesidad necesidad){
        this.necesidades.add(necesidad);
    }

    public List<Necesidad> obtenerNecesidadesInsatisfechas() {
        List<Necesidad> necesidadesInsatisfechas = new ArrayList<>();
        
        for (Necesidad necesidad : this.necesidades) {
            if (necesidad.isActiva() && !necesidad.estaSatisfecha()) {
                necesidadesInsatisfechas.add(necesidad);
            }
        }
        
        return necesidadesInsatisfechas;
    }
}
