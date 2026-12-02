package com.donaciones.serviciodonacionesydonantes.donante.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;

class ImportadorCSVTest {

    private final DonanteService donanteService = mock(DonanteService.class);
    private final ImportadorCSV importador = new ImportadorCSV(donanteService);

    @Test
    void importar_humanaYJuridica_creaAmbos() throws Exception {
        when(donanteService.buscarPorEmail(any())).thenReturn(null);
        String csv = """
            tipo,documentoTipo,documento,nombre,email,telefono
            HUMANA,DNI,12345678,Ana Perez,ana@mail.com
            JURIDICA,CUIT,30712345678,Empresa SA,empresa@mail.com,111222
            """;

        importador.importarArchivo(archivo("donantes.csv", csv));

        ArgumentCaptor<CrearDonanteDTO> captor = ArgumentCaptor.forClass(CrearDonanteDTO.class);
        verify(donanteService, times(2)).crear(captor.capture());
        List<CrearDonanteDTO> creados = captor.getAllValues();

        assertEquals("HUMANA", creados.get(0).tipoPersona());
        assertEquals("Ana", creados.get(0).personaHumana().nombre());
        assertEquals("Perez", creados.get(0).personaHumana().apellido());
        assertEquals(1, creados.get(0).personaGenerica().contactos().size());
        assertEquals("MAIL", creados.get(0).personaGenerica().contactos().get(0).tipo());

        assertEquals("JURIDICA", creados.get(1).tipoPersona());
        assertEquals("Empresa SA", creados.get(1).personaJuridica().razonSocial());
        assertEquals("ONG", creados.get(1).personaJuridica().tipoJuridico());
        assertEquals(2, creados.get(1).personaGenerica().contactos().size());
        assertEquals("SMS", creados.get(1).personaGenerica().contactos().get(1).tipo());
    }

    @Test
    void importar_sinTelefono_noCreaSms() throws Exception {
        when(donanteService.buscarPorEmail(any())).thenReturn(null);
        String csv = """
            tipo,documentoTipo,documento,nombre,email
            HUMANA,DNI,12345678,Ana Perez,ana@mail.com
            """;

        importador.importarArchivo(archivo("donantes.csv", csv));

        ArgumentCaptor<CrearDonanteDTO> captor = ArgumentCaptor.forClass(CrearDonanteDTO.class);
        verify(donanteService).crear(captor.capture());
        assertEquals(1, captor.getValue().personaGenerica().contactos().size());
    }

    @Test
    void importar_tipoInvalido_seInformaYSigueConLaProxima() throws Exception {
        String csv = """
            tipo,documentoTipo,documento,nombre,email
            FOO,DNI,12345678,Ana Perez,ana@mail.com
            HUMANA,DNI,87654321,Luis Gomez,luis@mail.com
            """;
        when(donanteService.crear(any())).thenReturn(UUID.randomUUID());

        ResultadoImportacion resultado = importador.importarArchivo(archivo("donantes.csv", csv));

        assertEquals(2, resultado.getFilasLeidas());
        assertEquals(1, resultado.getAgregados());
        assertEquals(1, resultado.getConError());
        assertTrue(resultado.getDetalle().get(0).startsWith("Fila 2: tipo de persona inválido"));
        verify(donanteService, times(1)).crear(any());
    }

    @Test
    void importar_emailExistente_actualiza_yDocumentoRepetido_seOmite() throws Exception {
        String csv = """
            tipo,documentoTipo,documento,nombre,email
            HUMANA,DNI,11111111,Ana Perez,ana@mail.com
            HUMANA,DNI,22222222,Luis Gomez,luis@mail.com
            """;
        Donante existente = mock(Donante.class);
        when(existente.getId()).thenReturn(UUID.randomUUID());
        when(existente.getPersona()).thenReturn(mock(com.donaciones.serviciodonacionesydonantes.persona.models.Persona.class));
        when(donanteService.buscarPorEmail("ana@mail.com")).thenReturn(existente);
        when(donanteService.crear(any())).thenReturn(null); // documento ya registrado con otro email

        ResultadoImportacion resultado = importador.importarArchivo(archivo("donantes.csv", csv));

        assertEquals(1, resultado.getExistentes());
        assertEquals(1, resultado.getOmitidos());
        assertEquals(0, resultado.getAgregados());
    }

    @Test
    void importar_filaCortaOVacia_noCrea() throws Exception {
        String csv = """
            tipo,documentoTipo,documento,nombre,email

            HUMANA,DNI,123
            """;

        ResultadoImportacion resultado = importador.importarArchivo(archivo("donantes.csv", csv));

        verify(donanteService, never()).crear(any());
        assertEquals(1, resultado.getConError()); // la fila corta se informa; la vacía no cuenta
    }

    private MockMultipartFile archivo(String nombre, String contenido) {
        return new MockMultipartFile("archivo", nombre, "text/csv", contenido.getBytes(StandardCharsets.UTF_8));
    }
}
