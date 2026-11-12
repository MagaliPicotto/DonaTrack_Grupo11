package com.donatrack.incentivos.perfil.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donatrack.incentivos.excepciones.NoEncontradoException;
import com.donatrack.incentivos.misiones.dominio.CatalogoMisionesDePrueba;
import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;
import com.donatrack.incentivos.perfil.repository.PerfilIncentivoRepositoryEnMemoria;

class GestorPerfilesIncentivoServiceTest {

    @Test
    void debeCrearPerfilConCategoriaYMisionInicial() {
        GestorPerfilesIncentivoService service = new GestorPerfilesIncentivoService(new PerfilIncentivoRepositoryEnMemoria());
        CategoriaDonante categoriaInicial = CatalogoMisionesDePrueba.crear().primeraCategoria();
        UUID idPersona = new UUID(0, 7);

        PerfilIncentivo perfil = service.crearPerfilIncentivo(idPersona, categoriaInicial, categoriaInicial.primeraMision());

        assertEquals(new UUID(0, 7), perfil.getIdPersona());
        assertEquals("COLABORADOR", perfil.getCategoria().getNombre().name());
        assertEquals("Primer gran aporte", perfil.getMisionActual().getMision().getDescripcion());
        assertTrue(perfil.isInsigniasVisibles());
    }

    @Test
    void eliminarDaDeBajaElPerfilSinBorrarlo() {
        PerfilIncentivoRepositoryEnMemoria repositorio = new PerfilIncentivoRepositoryEnMemoria();
        GestorPerfilesIncentivoService service = new GestorPerfilesIncentivoService(repositorio);
        CategoriaDonante categoriaInicial = CatalogoMisionesDePrueba.crear().primeraCategoria();
        UUID idPersona = new UUID(0, 8);
        service.crearPerfilIncentivo(idPersona, categoriaInicial, categoriaInicial.primeraMision());

        service.eliminarPerfilIncentivo(idPersona);

        assertThrows(NoEncontradoException.class, () -> service.getPerfilIncentivo(idPersona));
        assertTrue(service.getPerfilesIncentivos().isEmpty());
        assertFalse(repositorio.findById(idPersona).orElseThrow().estaActivo());
    }
}

