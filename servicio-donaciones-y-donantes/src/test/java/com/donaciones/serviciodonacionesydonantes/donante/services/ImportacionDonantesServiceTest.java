package com.donaciones.serviciodonacionesydonantes.donante.services;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class ImportacionDonantesServiceTest {

    private final DonanteService donanteService = mock(DonanteService.class);
    private final ImportadorCSV csv = mock(ImportadorCSV.class);
    private final ImportadorXLSX xlsx = mock(ImportadorXLSX.class);
    private final AsignadorUsuariosImportados asignador = mock(AsignadorUsuariosImportados.class);
    private final ImportacionDonantesService servicio =
        new ImportacionDonantesService(donanteService, csv, xlsx, asignador);

    @Test
    void importar_csv_delegaEnElImportadorCsv_yPideLosUsuariosEnSegundoPlano() throws Exception {
        MockMultipartFile archivo = archivo("donantes.csv");
        ResultadoImportacion resultado = new ResultadoImportacion();
        UUID nuevo = UUID.randomUUID();
        UUID existente = UUID.randomUUID();
        resultado.filaLeida();
        resultado.agregado(nuevo);
        resultado.filaLeida();
        resultado.existente(existente);
        when(csv.importarArchivo(archivo)).thenReturn(resultado);

        var respuesta = servicio.importarArchivo(archivo);

        assertTrue(respuesta.agregados() == 1 && respuesta.yaExistian() == 1 && respuesta.filasLeidas() == 2);
        verify(csv).importarArchivo(archivo);
        verify(asignador).asignarEnSegundoPlano(List.of(nuevo, existente));
    }

    @Test
    void importar_xlsx_delegaEnElImportadorXlsx() throws Exception {
        MockMultipartFile archivo = archivo("donantes.XLSX");
        when(xlsx.importarArchivo(archivo)).thenReturn(new ResultadoImportacion());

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
