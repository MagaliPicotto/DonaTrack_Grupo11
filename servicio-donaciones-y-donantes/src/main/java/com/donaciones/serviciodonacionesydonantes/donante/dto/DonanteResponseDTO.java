package com.donaciones.serviciodonacionesydonantes.donante.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;

/** Donante en los listados. cantidadDonaciones cuenta las donaciones independientes. */
public record DonanteResponseDTO(
    UUID id,
    String tipoPersona,         // "HUMANA" o "JURIDICA"
    String tipoDocumento,
    String documento,
    String nombreORazonSocial,
    List<ContactoDto> contactos,
    long cantidadDonaciones,
    LocalDate fechaBaja
) {

    public static DonanteResponseDTO de(Donante donante, long cantidadDonaciones) {
        Persona persona = donante.getPersona();
        DocumentoDto documento = DocumentoDto.de(persona.getDocumento());
        return new DonanteResponseDTO(
            donante.getId(),
            persona instanceof PersonaJuridica ? "JURIDICA" : "HUMANA",
            documento == null ? null : documento.tipo(),
            documento == null ? null : documento.detalle(),
            nombreORazonSocial(persona),
            ContactoDto.de(persona),
            cantidadDonaciones,
            donante.getFechaBaja()
        );
    }

    private static String nombreORazonSocial(Persona persona) {
        if (persona instanceof PersonaHumana humana) {
            return humana.getNombre() + " " + humana.getApellido();
        }
        if (persona instanceof PersonaJuridica juridica) {
            return juridica.getRazonSocial();
        }
        return null;
    }
}
