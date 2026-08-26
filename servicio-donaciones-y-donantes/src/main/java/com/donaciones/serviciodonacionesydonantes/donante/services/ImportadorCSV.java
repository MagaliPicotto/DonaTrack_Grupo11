package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;

@Component
public class ImportadorCSV extends Importador {

    private final DonanteService donanteService;

    public ImportadorCSV(DonanteService donanteService) {
        this.donanteService = donanteService;
    }

    @Override
    public List<CrearDonanteDTO> importarArchivo(String archivo) {
        List<CrearDonanteDTO> donantesImportados = new ArrayList<>();
        try {
            List<String> lineas = Files.readAllLines(Path.of(archivo));

            for (int i = 1; i < lineas.size(); i++) {
                String linea = lineas.get(i).trim();
                if (linea.isEmpty()) {
                    continue;
                }

                String[] columnas = linea.split(",");
                if (columnas.length < 5) {
                    continue;
                }

                donantesImportados.add(procesarColumna(columnas));
            }
        } catch (IOException e) {
            throw new RuntimeException("Error al leer el archivo CSV", e);
        }
        return donantesImportados;
    }

    protected CrearDonanteDTO procesarColumna(String[] columnas) {
        CrearDonanteDTO request = construirDonante(columnas);
        String email = columnas[4].trim();

        Donante donanteExistente = donanteService.buscarPorEmail(email);
        if (donanteExistente != null) {
            donanteService.modificar(donanteExistente.getId(), request);
        } else {
            donanteService.crear(request);
        }

        return request;
    }
}
