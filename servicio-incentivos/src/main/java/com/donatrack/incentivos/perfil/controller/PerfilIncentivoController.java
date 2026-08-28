package com.donatrack.incentivos.perfil.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.incentivos.misiones.dominio.CatalogoMisiones;
import com.donatrack.incentivos.misiones.dominio.MisionAsignada;
import com.donatrack.incentivos.perfil.dto.ConfigurarVisibilidadInsigniasRequest;
import com.donatrack.incentivos.perfil.dominio.Documento;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;
import com.donatrack.incentivos.perfil.dominio.TipoDocumento;
import com.donatrack.incentivos.perfil.dto.MisionAsignadaResponse;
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

    @PostMapping("/perfil-incentivo")
    public PerfilIncentivoResponse crearPerfilIncentivo(
        @RequestParam TipoDocumento tipoDocumento,
        @RequestParam String documento
    ) {
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        return construirRespuestaPerfil(
            gestorPerfilesIncentivoService.crearPerfilIncentivo(
                new Documento(tipoDocumento, documento),
                categoriaInicial,
                categoriaInicial.primeraMision()
            )
        );
    }

    @DeleteMapping("/perfil-incentivo")
    public void eliminarPerfilIncentivo(
        @RequestParam TipoDocumento tipoDocumento,
        @RequestParam String documento
    ) {
        gestorPerfilesIncentivoService.eliminarPerfilIncentivo(new Documento(tipoDocumento, documento));
    }

    @GetMapping("/perfil-incentivo")
    public PerfilIncentivoResponse getPerfilIncentivo(
        @RequestParam TipoDocumento tipoDocumento,
        @RequestParam String documento
    ) {
        return construirRespuestaPerfil(gestorPerfilesIncentivoService.getPerfilIncentivo(new Documento(tipoDocumento, documento)));
    }

    @GetMapping("/perfiles-incentivo")
    public List<PerfilIncentivoResponse> getPerfilesIncentivos() {
        return gestorPerfilesIncentivoService.getPerfilesIncentivos().stream()
            .map(this::construirRespuestaPerfil)
            .toList();
    }

    @PatchMapping("/perfil-incentivo/visibilidad-insignias")
    public PerfilIncentivoResponse configurarVisibilidadInsignias(
        @RequestParam TipoDocumento tipoDocumento,
        @RequestParam String documento,
        @RequestBody ConfigurarVisibilidadInsigniasRequest request
    ) {
        return construirRespuestaPerfil(
            gestorPerfilesIncentivoService.configurarVisibilidadInsignias(new Documento(tipoDocumento, documento), request.visible())
        );
    }

    @GetMapping("/perfil-incentivo/insignias")
    public List<String> getInsignias(
        @RequestParam TipoDocumento tipoDocumento,
        @RequestParam String documento
    ) {
        return gestorPerfilesIncentivoService.getInsignias(new Documento(tipoDocumento, documento));
    }

    private PerfilIncentivoResponse construirRespuestaPerfil(PerfilIncentivo perfil) {
        return new PerfilIncentivoResponse(
            perfil.getDocumento() == null || perfil.getDocumento().getTipo() == null ? null : perfil.getDocumento().getTipo().name(),
            perfil.getDocumento() == null ? null : perfil.getDocumento().getDetalle(),
            perfil.getCategoria().getNombre().name(),
            perfil.getMisionActual() == null ? null : perfil.getMisionActual().getMision().getDescripcion(),
            perfil.isInsigniasVisibles(),
            perfil.getMisionesCompletadas().stream().map(this::construirRespuestaMisionAsignada).toList(),
            perfil.getInsigniasObtenidas().stream().map(insignia -> insignia.getTextoDescriptivo()).toList()
        );
    }

    private MisionAsignadaResponse construirRespuestaMisionAsignada(MisionAsignada misionCompletada) {
        return new MisionAsignadaResponse(
            misionCompletada.getMision().getDescripcion(),
            misionCompletada.obtenerInsignia().getTextoDescriptivo(),
            misionCompletada.getFechaCompletada()
        );
    }
}

