package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;

@Service
public class ImportacionDonantesService {
    
    private final DonanteService donanteService;
    private final Map<String, Importador> importadores;

      public ImportacionDonantesService(
            DonanteService donanteService,
            ImportadorCSV importadorCSV,
            ImportadorXLSX importadorXLSX) {

        this.donanteService =
                donanteService;

        this.importadores =
                Map.of(
                        "csv", importadorCSV,
                        "xlsx", importadorXLSX
                );
    }

    public List<Donante> importarArchivo(String archivo) throws IOException {
        String extension = verificarExtension(archivo);
        Importador importador = importadores.get(extension);

        if (importador == null) {
            throw new IllegalArgumentException("No hay un importador registrado para la extensión: " + extension);
        }

        // Delegamos la importación en la estrategia correspondiente (Polimorfismo)
        importador.importarArchivo(archivo);
        return null; // O retornar la lista de donantes si lo requiere tu controlador
    }

    private String verificarExtension(String archivo) {
        int index = archivo.lastIndexOf('.');
        if (index == -1) {
            throw new IllegalArgumentException("El archivo no tiene una extensión válida.");
        }
        return archivo.substring(index + 1).toLowerCase();
    }
}
