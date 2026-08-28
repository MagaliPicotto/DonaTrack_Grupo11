package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;

@Component
public class ImportadorXLSX extends Importador {

    @Override
    public List<CrearDonanteDTO> importarArchivo(MultipartFile archivo) throws IOException {

        List<CrearDonanteDTO> donantesImportados = new ArrayList<>();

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

                donantesImportados.add(
                        construirDonante(columnas)
                );
            }
        }

        return donantesImportados;
    }

    private String[] procesarColumnas(Row row) {

        String[] columnas = new String[6];

        for (int j = 0; j < 6; j++) {

            Cell cell = row.getCell(
                    j,
                    Row.MissingCellPolicy.RETURN_BLANK_AS_NULL
            );

            if (cell == null) {
                columnas[j] = "";
            } else {
                columnas[j] = cell.toString().trim();
            }
        }

        return columnas;
    }
}