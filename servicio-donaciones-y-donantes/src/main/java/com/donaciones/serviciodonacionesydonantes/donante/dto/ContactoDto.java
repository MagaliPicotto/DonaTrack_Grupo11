package com.donaciones.serviciodonacionesydonantes.donante.dto;

import java.util.List;

import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;

import io.swagger.v3.oas.annotations.media.Schema;

public record ContactoDto(
    @Schema(example = "MAIL", allowableValues = {"WHATSAPP", "SMS", "MAIL"})
    String tipo,
    @Schema(example = "ana.perez@mail.com")
    String detalle,
    @Schema(example = "true")
    Boolean esPredeterminado
) {

    public static ContactoDto de(Contacto contacto) {
        return new ContactoDto(contacto.getTipo().name(), contacto.getDetalle(), contacto.esPredeterminado());
    }

    public static List<ContactoDto> de(Persona persona) {
        return persona.getContactos().stream().map(ContactoDto::de).toList();
    }
}
