
package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.donante.dto.ContactoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DireccionDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DocumentoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaHumanaRequestDTO;
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaJuridicaRequestDTO;
import com.donaciones.serviciodonacionesydonantes.persona.models.Genero;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;

public abstract class Importador {

    public abstract List<CrearDonanteDTO> importarArchivo(String archivo)
            throws IOException;

    protected CrearDonanteDTO construirDonante(String[] columnas) {

        String tipoPersona = columnas[0].trim().toUpperCase();

        TipoDocumento tipoDocumento =
                TipoDocumento.valueOf(
                        columnas[1].trim().toUpperCase()
                );

        String documento = columnas[2].trim();
        String nombreORazonSocial = columnas[3].trim();
        String email = columnas[4].trim();

        String telefono = columnas.length > 5
                ? columnas[5].trim()
                : null;

        PersonaDto persona = new PersonaDto(
                construirContactos(email, telefono),
                new DireccionDto(
                        "",
                        0,
                        "",
                        "",
                        "",
                        "",
                        ""
                ),
                new DocumentoDto(
                        tipoDocumento.name(),
                        documento
                )
        );

        return switch (tipoPersona) {

            case "HUMANA" -> {

                String[] partes =
                        nombreORazonSocial.split(" ", 2);

                yield new CrearDonanteDTO(
                        tipoPersona,
                        new PersonaHumanaRequestDTO(
                                partes[0],
                                partes.length > 1
                                        ? partes[1]
                                        : "",
                                null,
                                Genero.OTRO
                        ),
                        null,
                        persona
                );
            }

            case "JURIDICA" -> new CrearDonanteDTO(
                    tipoPersona,
                    null,
                    new PersonaJuridicaRequestDTO(
                            nombreORazonSocial,
                            List.of(),
                            "ONG",
                            ""
                    ),
                    persona
            );

            default -> throw new IllegalArgumentException(
                    "Tipo de persona inválido: " + tipoPersona
            );
        };
    }

    protected List<ContactoDto> construirContactos(
            String email,
            String telefono) {

        List<ContactoDto> contactos =
                new ArrayList<>();

        contactos.add(
                new ContactoDto(
                        "MAIL",
                        email,
                        true
                )
        );

        if (telefono != null && !telefono.isBlank()) {
            contactos.add(
                    new ContactoDto(
                            "TELEFONO",
                            telefono,
                            false
                    )
            );
        }

        return contactos;
    }
}