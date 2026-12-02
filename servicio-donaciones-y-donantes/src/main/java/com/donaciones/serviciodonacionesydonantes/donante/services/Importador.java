package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.web.multipart.MultipartFile;

import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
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

    // El archivo no trae dirección y toda persona necesita una ciudad del catálogo de ubicaciones: los donantes
    // nuevos se crean con esta. Los que ya existían conservan la suya (ver conDireccionDe).
    static final String CIUDAD_POR_DEFECTO = "CABA";
    static final String PROVINCIA_POR_DEFECTO = "Buenos Aires";
    static final String PAIS_POR_DEFECTO = "Argentina";

    /** Mismos datos del archivo, pero con la dirección que ya tenía el donante (para no pisarla con la de defecto). */
    protected static CrearDonanteDTO conDireccionDe(CrearDonanteDTO dto, Donante existente) {
        DireccionDto actual = DireccionDto.de(existente.getPersona().getDireccion());
        if (actual == null) {
            return dto;
        }
        PersonaDto persona = dto.personaGenerica();
        return new CrearDonanteDTO(dto.tipoPersona(), dto.personaHumana(), dto.personaJuridica(),
            new PersonaDto(persona.contactos(), actual, persona.documento()));
    }

    /** Crea o actualiza los donantes del archivo. Devuelve los ids de los donantes procesados (nuevos o existentes). */
    public abstract ResultadoImportacion importarArchivo(MultipartFile archivo) throws IOException;

    /**
     * Crea o actualiza el donante de una fila y lo anota en el resultado. Si la fila tiene un error (dato inválido,
     * falta el mail, el alta falla) se anota y se sigue con la próxima: una fila mala no corta la importación.
     */
    protected void procesarFila(int fila, String[] columnas, DonanteService donanteService,
            ResultadoImportacion resultado) {
        resultado.filaLeida();
        try {
            if (columnas.length < 5) {
                throw new IllegalArgumentException("faltan columnas (se esperan al menos 5)");
            }
            CrearDonanteDTO dto = construirDonante(columnas);
            Donante existente = donanteService.buscarPorEmail(email(dto));
            if (existente != null) {
                donanteService.modificar(existente.getId(), conDireccionDe(dto, existente));
                resultado.existente(existente.getId());
                return;
            }
            UUID id = donanteService.crear(dto);
            if (id == null) {
                resultado.omitido(fila, "el documento ya está registrado con otro email");
            } else {
                resultado.agregado(id);
            }
        } catch (RuntimeException e) {
            resultado.error(fila, e.getMessage());
        }
    }

    private static String email(CrearDonanteDTO dto) {
        return dto.personaGenerica().contactos().stream()
            .filter(contacto -> contacto.tipo().equalsIgnoreCase("MAIL"))
            .map(ContactoDto::detalle)
            .filter(detalle -> detalle != null && !detalle.isBlank())
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("falta el email"));
    }

    protected CrearDonanteDTO construirDonante(String[] columnas) {
        String tipoPersona = columnas[0].replace("\"", "").trim().toUpperCase();
        String tipoDocumentoTexto = columnas[1].replace("\"", "").trim().toUpperCase();
        TipoDocumento tipoDocumento;
        try {
            tipoDocumento = TipoDocumento.valueOf(tipoDocumentoTexto);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("tipo de documento inválido: " + tipoDocumentoTexto);
        }
        String documento = columnas[2].replace("\"", "").trim();
        String nombreORazonSocial = columnas[3].replace("\"", "").trim();
        String email = columnas[4].replace("\"", "").trim();
        String telefono = columnas.length > 5 ? columnas[5].replace("\"", "").trim() : null;

        PersonaDto persona = new PersonaDto(
            construirContactos(email, telefono),
            new DireccionDto("", 0, CIUDAD_POR_DEFECTO, PROVINCIA_POR_DEFECTO, PAIS_POR_DEFECTO, "", ""),
            new DocumentoDto(tipoDocumento.name(), documento)
        );

        return switch (tipoPersona) {
            case "HUMANA" -> {
                String[] partes = nombreORazonSocial.split(" ", 2);
                yield new CrearDonanteDTO(
                    tipoPersona,
                    new PersonaHumanaRequestDTO(
                        partes[0],
                        partes.length > 1 ? partes[1] : "",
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
            default -> throw new IllegalArgumentException("tipo de persona inválido (HUMANA o JURIDICA): " + tipoPersona);
        };
    }

    protected List<ContactoDto> construirContactos(String email, String telefono) {
        List<ContactoDto> contactos = new ArrayList<>();
        contactos.add(new ContactoDto("MAIL", email, true));

        if (telefono != null && !telefono.isBlank()) {
            contactos.add(new ContactoDto("SMS", telefono, false));
        }

        return contactos;
    }
}
