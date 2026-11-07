package com.donaciones.serviciodonacionesydonantes.donante.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;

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
    void importar_tipoInvalido_lanzaYNoCrea() {
        String csv = """
            tipo,documentoTipo,documento,nombre,email
            FOO,DNI,12345678,Ana Perez,ana@mail.com
            """;

        assertThrows(IllegalArgumentException.class, () -> importador.importarArchivo(archivo("donantes.csv", csv)));
        verify(donanteService, never()).crear(any());
    }

    @Test
    void importar_filaCortaOVacia_noCrea() throws Exception {
        String csv = """
            tipo,documentoTipo,documento,nombre,email

            HUMANA,DNI,123
            """;

        importador.importarArchivo(archivo("donantes.csv", csv));

        verify(donanteService, never()).crear(any());
    }

    private MockMultipartFile archivo(String nombre, String contenido) {
        return new MockMultipartFile("archivo", nombre, "text/csv", contenido.getBytes(StandardCharsets.UTF_8));
    }
}
