package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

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
    public ResultadoImportacion importarArchivo(MultipartFile archivo) throws IOException {
        ResultadoImportacion resultado = new ResultadoImportacion();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(archivo.getInputStream(), StandardCharsets.UTF_8))) {
            reader.readLine(); // saltea encabezado
            String linea;
            int fila = 1; // la 1 es el encabezado
            while ((linea = reader.readLine()) != null) {
                fila++;
                linea = linea.trim();
                if (linea.isEmpty() || linea.replace(",", "").replace(";", "").isBlank()) {
                    continue; // filas vacías (Excel suele agregar ",,,," o ";;;" al final)
                }
                procesarFila(fila, linea.split(","), donanteService, resultado);
            }
        }
        return resultado;
    }

}