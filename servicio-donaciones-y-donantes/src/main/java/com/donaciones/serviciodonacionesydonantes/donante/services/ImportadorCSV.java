package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.io.BufferedReader;
import java.io.IOException;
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
    public void importarArchivo(MultipartFile archivo) throws IOException {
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
                procesarDonante(dto);            
        }
    }
}

private void procesarDonante(CrearDonanteDTO dto) {
        String email = obtenerEmail(dto);
        Donante existente = donanteService.buscarPorEmail(email);

        if (existente != null) {
            donanteService.modificar(existente.getId(), dto);
        } else {
            donanteService.crear(dto);
        }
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