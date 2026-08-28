package com.donatrack.incentivos.perfil.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.donatrack.incentivos.misiones.dominio.CatalogoMisiones;
import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;
import com.donatrack.incentivos.perfil.dominio.Documento;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;
import com.donatrack.incentivos.perfil.dominio.TipoDocumento;

class GestorPerfilesIncentivoServiceTest {

    @Test
    void debeCrearPerfilConCategoriaYMisionInicial() {
        GestorPerfilesIncentivoService service = new GestorPerfilesIncentivoService();
        CategoriaDonante categoriaInicial = new CatalogoMisiones().primeraCategoria();
        Documento documento = new Documento(TipoDocumento.DNI, "7");

        PerfilIncentivo perfil = service.crearPerfilIncentivo(documento, categoriaInicial, categoriaInicial.primeraMision());

        assertEquals(TipoDocumento.DNI, perfil.getDocumento().getTipo());
        assertEquals("7", perfil.getDocumento().getDetalle());
        assertEquals("COLABORADOR", perfil.getCategoria().getNombre().name());
        assertEquals("Primer gran aporte", perfil.getMisionActual().getMision().getDescripcion());
        assertTrue(perfil.isInsigniasVisibles());
    }
}

