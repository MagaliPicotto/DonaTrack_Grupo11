package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;

@Component
public class ImportadorCSV extends Importador {

    private final DonanteService donanteService;

    public ImportadorCSV(DonanteService donanteService) {
        this.donanteService = donanteService;
    }

    @Override
    public List<CrearDonanteDTO> importarArchivo(MultipartFile archivo) throws IOException {
        List<CrearDonanteDTO> donantesImportados = new ArrayList<>();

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

                donantesImportados.add(
                        construirDonante(columnas)
                );
            }
        }

        return donantesImportados;
    }
}
