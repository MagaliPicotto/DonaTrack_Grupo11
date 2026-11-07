package com.donaciones.serviciodonacionesydonantes.donante.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class ImportacionDonantesServiceTest {

    private final DonanteService donanteService = mock(DonanteService.class);
    private final ImportadorCSV csv = mock(ImportadorCSV.class);
    private final ImportadorXLSX xlsx = mock(ImportadorXLSX.class);
    private final ImportacionDonantesService servicio = new ImportacionDonantesService(donanteService, csv, xlsx);

    @Test
    void importar_csv_delegaEnElImportadorCsv() throws Exception {
        MockMultipartFile archivo = archivo("donantes.csv");

        assertEquals("La importacion se realizo correctamente.", servicio.importarArchivo(archivo));
        verify(csv).importarArchivo(archivo);
    }

    @Test
    void importar_xlsx_delegaEnElImportadorXlsx() throws Exception {
        MockMultipartFile archivo = archivo("donantes.XLSX");

        servicio.importarArchivo(archivo);

        verify(xlsx).importarArchivo(archivo);
    }

    @Test
    void importar_sinNombre_lanza() {
        MockMultipartFile archivo = new MockMultipartFile("archivo", null, "text/plain", new byte[0]);

        assertThrows(IllegalArgumentException.class, () -> servicio.importarArchivo(archivo));
    }

    @Test
    void importar_sinExtension_lanza() {
        assertThrows(IllegalArgumentException.class, () -> servicio.importarArchivo(archivo("donantes")));
    }

    @Test
    void importar_otraExtension_lanza() {
        assertThrows(IllegalArgumentException.class, () -> servicio.importarArchivo(archivo("donantes.txt")));
    }

    private MockMultipartFile archivo(String nombre) {
        return new MockMultipartFile("archivo", nombre, "text/plain", "x".getBytes(StandardCharsets.UTF_8));
    }
}
