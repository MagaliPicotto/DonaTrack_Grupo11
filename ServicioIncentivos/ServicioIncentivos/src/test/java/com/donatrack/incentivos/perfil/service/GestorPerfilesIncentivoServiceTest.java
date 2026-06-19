package com.donatrack.incentivos.perfil.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.donatrack.incentivos.misiones.dominio.CatalogoMisiones;
import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivoDonante;

class GestorPerfilesIncentivoServiceTest {

    @Test
    void debeCrearPerfilConCategoriaYMisionInicial() {
        GestorPerfilesIncentivoService service = new GestorPerfilesIncentivoService();
        CategoriaDonante categoriaInicial = new CatalogoMisiones().primeraCategoria();

        PerfilIncentivoDonante perfil = service.crearPerfilIncentivo(7L, categoriaInicial, categoriaInicial.primeraMision());

        assertEquals(7L, perfil.getIdDonante());
        assertEquals("COLABORADOR", perfil.getCategoria().getNombre().name());
        assertEquals("Primer gran aporte", perfil.getMisionActual().getDescripcion());
        assertTrue(perfil.isInsigniasVisibles());
    }
}
