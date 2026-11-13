package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.io.InputStreamReader;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.donaciones.serviciodonacionesydonantes.donante.dto.ContactoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;

@Component
public class ImportadorCSV extends Importador {

    private final DonanteService donanteService;

    public ImportadorCSV(DonanteService donanteService) {
        this.donanteService = donanteService;
    }

    @Override
    public List<UUID> importarArchivo(MultipartFile archivo) throws IOException {
        List<UUID> procesados = new ArrayList<>();
       // List<CrearDonanteDTO> donantesImportados = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(archivo.getInputStream()))) {

            reader.readLine(); // saltea encabezado

            String linea;

            while ((linea = reader.readLine()) != null) {

                linea = linea.trim();

                if (linea.isEmpty()) {
                    continue;
                }

                String[] columnas = linea.split(",");

                if (columnas.length < 5) {
                    continue;
                }

                CrearDonanteDTO dto = construirDonante(columnas);
                UUID id = procesarDonante(dto);
                if (id != null) {
                    procesados.add(id);
                }
            }
        }
        return procesados;
    }

    /** Devuelve el id del donante, o null si no se pudo crear (documento ya registrado con otro email). */
    private UUID procesarDonante(CrearDonanteDTO dto) {
        String email = obtenerEmail(dto);
        Donante existente = donanteService.buscarPorEmail(email);

        if (existente != null) {
            donanteService.modificar(existente.getId(), conDireccionDe(dto, existente));
            return existente.getId();
        }
        return donanteService.crear(dto);
    }

    private String obtenerEmail(CrearDonanteDTO dto) {
        return dto.personaGenerica()
                .contactos()
                .stream()
                .filter(contacto -> contacto.tipo().equalsIgnoreCase("MAIL"))
                .map(ContactoDto::detalle)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("El donante no posee email"));
    }
}