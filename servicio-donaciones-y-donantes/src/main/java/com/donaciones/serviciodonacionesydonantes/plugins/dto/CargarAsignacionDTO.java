package com.donaciones.serviciodonacionesydonantes.plugins.dto;

import java.util.UUID;
import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;

public class CargarAsignacionDTO {
    private final UUID id;
    private final float volumen;
    private final float altura;
    private final float peso;
    private final DireccionDTO direccion;

    public CargarAsignacionDTO(UUID id, float volumen, float altura, float peso, Direccion direccion) {
        this.id = id;
        this.volumen = volumen;
        this.altura = altura;
        this.peso = peso;
        this.direccion = direccion == null ? null : DireccionDTO.de(direccion);
    }

    public UUID getId() {
        return id;
    }

    public float getVolumen() {
        return volumen;
    }

    public float getAltura() {
        return altura;
    }

    public float getPeso() {
        return peso;
    }

    public DireccionDTO getDireccion() {
        return direccion;
    }

    /** Solo los campos que esperan el broker y logística (no la entidad JPA con su id y la ciudad del catálogo). */
    public record DireccionDTO(
        String calle,
        int numero,
        String ciudad,
        String provincia,
        String pais,
        String departamento,
        String codigoPostal
    ) {
        static DireccionDTO de(Direccion direccion) {
            return new DireccionDTO(
                direccion.getCalle(),
                direccion.getNumero(),
                direccion.getCiudad(),
                direccion.getProvincia(),
                direccion.getPais(),
                direccion.getDepartamento(),
                direccion.getCodigoPostal()
            );
        }
    }
}
