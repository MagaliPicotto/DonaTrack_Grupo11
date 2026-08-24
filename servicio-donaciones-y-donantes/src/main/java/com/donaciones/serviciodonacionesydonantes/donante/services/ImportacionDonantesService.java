package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.donante.dto.ContactoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DireccionDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DocumentoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaHumanaRequestDTO;
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaJuridicaRequestDTO;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.persona.models.Genero;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;

@Service
public class ImportacionDonantesService {

    private final DonanteService donanteService;

    public ImportacionDonantesService(DonanteService donanteService) {
        this.donanteService = donanteService;
    }

    public void importar(String archivo) throws IOException {
        List<String> lineas = Files.readAllLines(Path.of(archivo));

        for (int i = 1; i < lineas.size(); i++) {
            String linea = lineas.get(i).trim();
            if (linea.isEmpty())
                continue;

            String[] columnas = linea.split(",");
            if (columnas.length < 5)
                continue;

            String tipoPersona = columnas[0].trim().toUpperCase();
            TipoDocumento tipoDocumento = TipoDocumento.valueOf(columnas[1].trim().toUpperCase());
            String documento = columnas[2].trim();
            String nombreORazonSocial = columnas[3].trim();
            String email = columnas[4].trim();
            String telefono = columnas.length > 5 ? columnas[5].trim() : null;

            CrearDonanteDTO request = construirRequest(
                    tipoPersona, tipoDocumento, documento, nombreORazonSocial, email, telefono);

            Donante donanteExistente = donanteService.buscarPorEmail(email);

            if (donanteExistente != null) {
                donanteService.modificar(donanteExistente.getId(), request);
            } else {
                donanteService.crear(request);
            }
        }
    }

    private CrearDonanteDTO construirRequest(String tipoPersona, TipoDocumento tipoDocumento, String documento,
            String nombreORazonSocial, String email, String telefono) {
        PersonaDto personaGenerica = new PersonaDto(
                construirContactos(email, telefono),
                new DireccionDto("", 0, "", "", "", "", ""),
                new DocumentoDto(tipoDocumento.name(), documento));

        return switch (tipoPersona) {
            case "HUMANA" -> {
                String[] partes = nombreORazonSocial.split(" ", 2);
                yield new CrearDonanteDTO(
                        tipoPersona,
                        new PersonaHumanaRequestDTO(
                                partes[0],
                                partes.length > 1 ? partes[1] : "",
                                null,
                                Genero.OTRO),
                        null,
                        personaGenerica);
            }
            case "JURIDICA" -> new CrearDonanteDTO(
                    tipoPersona,
                    null,
                    new PersonaJuridicaRequestDTO(nombreORazonSocial, List.of(), "ONG", ""),
                    personaGenerica);
            default -> throw new IllegalArgumentException("Tipo de persona no válido: " + tipoPersona);
        };
    }

    private List<ContactoDto> construirContactos(String email, String telefono) {
        List<ContactoDto> contactos = new ArrayList<>();
        contactos.add(new ContactoDto("MAIL", email, true));
        if (telefono != null && !telefono.isEmpty()) {
            contactos.add(new ContactoDto("MAIL", telefono, false));
        }
        return contactos;
    }
}
