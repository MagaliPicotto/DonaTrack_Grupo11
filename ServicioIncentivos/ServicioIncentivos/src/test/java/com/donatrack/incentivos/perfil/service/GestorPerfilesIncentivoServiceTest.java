package com.donatrack.incentivos.perfil.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.donatrack.incentivos.misiones.dominio.CatalogoMisiones;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivoDonante;

class GestorPerfilesIncentivoServiceTest {

    @Test
    void debeCrearPerfilConCategoriaYMisionInicial() {
        GestorPerfilesIncentivoService service = new GestorPerfilesIncentivoService(new CatalogoMisiones());

        PerfilIncentivoDonante perfil = service.crearPerfilIncentivo(7L);

        assertEquals(7L, perfil.getIdDonante());
        assertEquals("COLABORADOR", perfil.getCategoria().getNombre().name());
        assertEquals("Primer gran aporte", perfil.getMisionActual().getDescripcion());
        assertTrue(perfil.isInsigniasVisibles());
    }
}
