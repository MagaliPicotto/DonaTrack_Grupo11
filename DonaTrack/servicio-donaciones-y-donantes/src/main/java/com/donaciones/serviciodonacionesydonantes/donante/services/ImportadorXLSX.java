package com.donaciones.serviciodonacionesydonantes.donante.services;

import com.donaciones.serviciodonacionesydonantes.donante.dto.*;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.springframework.stereotype.Component;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
public class ImportadorXLSX extends Importador {

    private final DonanteService donanteService;

    public ImportadorXLSX(DonanteService donanteService) {
        this.donanteService = donanteService;
    }

    @Override
    public List<CrearDonanteDTO> importarArchivo(String archivo) {
        List<CrearDonanteDTO> donantesImportados = new ArrayList<>();
        
        try (FileInputStream fis = new FileInputStream(archivo);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheetAt(0); // Tomamos la primera solapa del Excel
            
            // Iteramos desde la fila 1 para saltarnos los encabezados
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                List<String> columnas = procesarColumnas(row);
                if (columnas.size() < 5) continue;
                String[] arrayColumnas = columnas.toArray(new String[0]);

                CrearDonanteDTO donante = construirDonante(arrayColumnas);
          
                if (donante != null) {
                    donantesImportados.add(donante);
                }
            }

        } catch (IOException e) {
            throw new RuntimeException("Error al leer el archivo XLSX", e);
        }

        return donantesImportados;
    }

    protected List<String> procesarColumnas(Row row) {
        List<String> columnas = new ArrayList<>();
        // Asumimos que las columnas son: 0:TipoPersona, 1:TipoDoc, 2:NroDoc, 3:Nombre/RazonSocial, 4:Email, 5:Telefono
        for (int j = 0; j < 6; j++) {
            Cell cell = row.getCell(j, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
            if (cell == null) {
                columnas.add("");
            } else {
                cell.setCellType(CellType.STRING);
                columnas.add(cell.getStringCellValue().trim());
            }
        }
        return columnas;
    }

}