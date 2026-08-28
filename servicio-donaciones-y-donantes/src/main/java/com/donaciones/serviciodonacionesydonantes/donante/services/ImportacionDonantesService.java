package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.donaciones.serviciodonacionesydonantes.donante.dto.ContactoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;

@Service
public class ImportacionDonantesService {

    private final DonanteService donanteService;
    private final Map<String, Importador> importadores;

    public ImportacionDonantesService(
            DonanteService donanteService,
            ImportadorCSV importadorCSV,
            ImportadorXLSX importadorXLSX) {

        this.donanteService = donanteService;

        this.importadores = Map.of(
                "csv", importadorCSV,
                "xlsx", importadorXLSX
        );
    }

    public List<CrearDonanteDTO> importarArchivo(MultipartFile archivo) throws IOException {

        String extension = verificarExtension(
                archivo.getOriginalFilename()
        );

        Importador importador = importadores.get(extension);

        if (importador == null) {
            throw new IllegalArgumentException(
                    "No hay un importador registrado para la extensión: " + extension
            );
        }

        List<CrearDonanteDTO> donantes =
                importador.importarArchivo(archivo);

        for (CrearDonanteDTO dto : donantes) {

            String email = obtenerEmail(dto);

            Donante existente =
                    donanteService.buscarPorEmail(email);

            if (existente != null) {
                donanteService.modificar(
                        existente.getId(),
                        dto
                );
            } else {
                donanteService.crear(dto);
            }
        }

        return donantes;
    }

    private String verificarExtension(String nombreArchivo) {

        if (nombreArchivo == null) {
            throw new IllegalArgumentException(
                    "El archivo no tiene nombre."
            );
        }

        int index = nombreArchivo.lastIndexOf('.');

        if (index == -1) {
            throw new IllegalArgumentException(
                    "El archivo no tiene una extensión válida."
            );
        }

        return nombreArchivo
                .substring(index + 1)
                .toLowerCase();
    }

    private String obtenerEmail(CrearDonanteDTO dto) {

        return dto.personaGenerica()
                .contactos()
                .stream()
                .filter(contacto ->
                        contacto.tipo().equalsIgnoreCase("MAIL")
                )
                .map(ContactoDto::detalle)
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "El donante no posee email"
                        )
                );
    }
}
