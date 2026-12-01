package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.donante.dto.ResultadoImportacionResponse;
import org.springframework.web.multipart.MultipartFile;

import com.donaciones.serviciodonacionesydonantes.donante.dto.ContactoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;

@Service
public class ImportacionDonantesService {

    private final DonanteService donanteService;
    private final Map<String, Importador> importadores;
    private final AsignadorUsuariosImportados asignadorUsuarios;

    public ImportacionDonantesService(
            DonanteService donanteService,
            ImportadorCSV importadorCSV,
            ImportadorXLSX importadorXLSX,
            AsignadorUsuariosImportados asignadorUsuarios) {

        this.donanteService = donanteService;
        this.asignadorUsuarios = asignadorUsuarios;

        this.importadores = Map.of(
                "csv", importadorCSV,
                "xlsx", importadorXLSX
        );
    }

    public ResultadoImportacionResponse importarArchivo(MultipartFile archivo) throws IOException {

        String extension = verificarExtension(
                archivo.getOriginalFilename()
        );

        Importador importador = importadores.get(extension);

        if (importador == null) {
            throw new IllegalArgumentException(
                    "No hay un importador registrado para la extensión: " + extension
            );
        }

        ResultadoImportacion resultado = importador.importarArchivo(archivo);
        // Las personas ya quedaron guardadas; los usuarios (y sus mails con la contraseña temporal) se generan
        // en segundo plano porque con miles de filas tarda minutos.
        asignadorUsuarios.asignarEnSegundoPlano(resultado.procesados());
        return ResultadoImportacionResponse.de(resultado);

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
