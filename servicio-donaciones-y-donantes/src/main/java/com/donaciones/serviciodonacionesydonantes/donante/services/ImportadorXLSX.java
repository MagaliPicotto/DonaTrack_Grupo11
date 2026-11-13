package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.donaciones.serviciodonacionesydonantes.donante.dto.ContactoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;

@Component
public class ImportadorXLSX extends Importador {

    private final DonanteService donanteService;

    public ImportadorXLSX(DonanteService donanteService) {
        this.donanteService = donanteService;
    }

    @Override
    public List<UUID> importarArchivo(MultipartFile archivo) throws IOException {
        List<UUID> procesados = new ArrayList<>();


        try (Workbook workbook = new XSSFWorkbook(archivo.getInputStream())) {

            Sheet sheet = workbook.getSheetAt(0);

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {

                Row row = sheet.getRow(i);

                if (row == null) {
                    continue;
                }

                String[] columnas = procesarColumnas(row);

                if (columnas[0].isBlank()) {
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

    private String[] procesarColumnas(Row row) {

        String[] columnas = new String[6];

        for (int j = 0; j < 6; j++) {

            Cell cell = row.getCell(
                    j,
                    Row.MissingCellPolicy.RETURN_BLANK_AS_NULL
            );

            columnas[j] = obtenerValorCelda(cell);

        }

        return columnas;
    }
    private String obtenerValorCelda(Cell cell) {
        if (cell == null) {
            return "";
        }
        
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue().trim();
            case NUMERIC -> {
                // Evita que los números enteros (como DNI o CUIT) se conviertan en formato con decimales (ej: 12345678.0)
                double valor = cell.getNumericCellValue();
                if (valor == Math.floor(valor)) {
                    yield String.valueOf((long) valor);
                } else {
                    yield String.valueOf(valor);
                }
            }
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue()).trim();
            case FORMULA -> cell.getCellFormula().trim();
            default -> "";
        };
    }
}