package com.donatrack.incentivos.perfil.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.incentivos.misiones.dominio.CatalogoMisiones;
import com.donatrack.incentivos.misiones.dominio.MisionCompletada;
import com.donatrack.incentivos.perfil.dto.ConfigurarVisibilidadInsigniasRequest;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivoDonante;
import com.donatrack.incentivos.perfil.dto.MisionCompletadaResponse;
import com.donatrack.incentivos.perfil.dto.PerfilIncentivoResponse;
import com.donatrack.incentivos.perfil.service.GestorPerfilesIncentivoService;

@RestController
public class PerfilIncentivoController {

    private final GestorPerfilesIncentivoService gestorPerfilesIncentivoService;
    private final CatalogoMisiones catalogoMisiones;

    public PerfilIncentivoController(
        GestorPerfilesIncentivoService gestorPerfilesIncentivoService,
        CatalogoMisiones catalogoMisiones
    ) {
        this.gestorPerfilesIncentivoService = gestorPerfilesIncentivoService;
        this.catalogoMisiones = catalogoMisiones;
    }

    @PostMapping("/donantes/{idDonante}/perfil-incentivo")
    public PerfilIncentivoResponse crearPerfilIncentivo(@PathVariable Long idDonante) {
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        return construirRespuestaPerfil(
            gestorPerfilesIncentivoService.crearPerfilIncentivo(
                idDonante,
                categoriaInicial,
                categoriaInicial.primeraMision()
            )
        );
    }

    @DeleteMapping("/donantes/{idDonante}/perfil-incentivo")
    public void eliminarPerfilIncentivo(@PathVariable Long idDonante) {
        gestorPerfilesIncentivoService.eliminarPerfilIncentivo(idDonante);
    }

    @GetMapping("/donantes/{idDonante}/perfil-incentivo")
    public PerfilIncentivoResponse getPerfilIncentivo(@PathVariable Long idDonante) {
        return construirRespuestaPerfil(gestorPerfilesIncentivoService.getPerfilIncentivo(idDonante));
    }

    @GetMapping("/perfiles-incentivo")
    public List<PerfilIncentivoResponse> getPerfilesIncentivos() {
        return gestorPerfilesIncentivoService.getPerfilesIncentivos().stream()
            .map(this::construirRespuestaPerfil)
            .toList();
    }

    @PatchMapping("/donantes/{idDonante}/perfil-incentivo/visibilidad-insignias")
    public PerfilIncentivoResponse configurarVisibilidadInsignias(
        @PathVariable Long idDonante,
        @RequestBody ConfigurarVisibilidadInsigniasRequest request
    ) {
        return construirRespuestaPerfil(
            gestorPerfilesIncentivoService.configurarVisibilidadInsignias(idDonante, request.visible())
        );
    }

    @GetMapping("/donantes/{idDonante}/perfil-incentivo/insignias")
    public List<String> getInsignias(@PathVariable Long idDonante) {
        return gestorPerfilesIncentivoService.getInsignias(idDonante);
    }

    private PerfilIncentivoResponse construirRespuestaPerfil(PerfilIncentivoDonante perfil) {
        return new PerfilIncentivoResponse(
            perfil.getIdDonante(),
            perfil.getCategoria().getNombre().name(),
            perfil.getMisionActual() == null ? null : perfil.getMisionActual().getDescripcion(),
            perfil.isInsigniasVisibles(),
            perfil.getMisionesCompletadas().stream().map(this::construirRespuestaMisionCompletada).toList(),
            perfil.getInsigniasObtenidas().stream().map(insignia -> insignia.getTextoDescriptivo()).toList()
        );
    }

    private MisionCompletadaResponse construirRespuestaMisionCompletada(MisionCompletada misionCompletada) {
        return new MisionCompletadaResponse(
            misionCompletada.getMision().getDescripcion(),
            misionCompletada.getInsignia().getTextoDescriptivo(),
            misionCompletada.getFechaCompletada()
        );
    }
}
