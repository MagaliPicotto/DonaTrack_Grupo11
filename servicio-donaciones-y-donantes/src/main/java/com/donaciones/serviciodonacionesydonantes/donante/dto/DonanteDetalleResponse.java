package com.donaciones.serviciodonacionesydonantes.donante.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Detalle de un donante. Según tipoPersona vienen los datos de humana (nombre, apellido, fechaNacimiento,
 * genero) o de jurídica (razonSocial, tipoJuridico, rubro); los del otro tipo no se serializan.
 * fechaBaja: null si está activo.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record DonanteDetalleResponse(
    UUID id,
    String tipoPersona,
    String nombre,
    String apellido,
    LocalDate fechaNacimiento,
    String genero,
    String razonSocial,
    String tipoJuridico,
    String rubro,
    DocumentoDto documento,
    DireccionDto direccion,
    List<ContactoDto> contactos,
    LocalDate ultimaInteraccion,
    LocalDate fechaBaja
) {

    public static DonanteDetalleResponse de(Donante donante) {
        Persona persona = donante.getPersona();
        PersonaHumana humana = persona instanceof PersonaHumana h ? h : null;
        PersonaJuridica juridica = persona instanceof PersonaJuridica j ? j : null;
        return new DonanteDetalleResponse(
            donante.getId(),
            juridica != null ? "JURIDICA" : "HUMANA",
            humana == null ? null : humana.getNombre(),
            humana == null ? null : humana.getApellido(),
            humana == null ? null : humana.getFechaNacimiento(),
            humana == null || humana.getGenero() == null ? null : humana.getGenero().name(),
            juridica == null ? null : juridica.getRazonSocial(),
            juridica == null || juridica.getTipo() == null ? null : juridica.getTipo().name(),
            juridica == null ? null : juridica.getRubro(),
            DocumentoDto.de(persona.getDocumento()),
            DireccionDto.de(persona.getDireccion()),
            ContactoDto.de(persona),
            donante.getUltimaInteraccion(),
            donante.getFechaBaja()
        );
    }
}
