package com.donatrack.incentivos.perfil.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import com.donatrack.incentivos.seguridad.Permisos;
import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.incentivos.misiones.dominio.CatalogoMisiones;
import com.donatrack.incentivos.misiones.dominio.MisionAsignada;
import com.donatrack.incentivos.perfil.dto.ConfigurarVisibilidadInsigniasRequest;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;
import com.donatrack.incentivos.perfil.dto.MisionAsignadaResponse;
import com.donatrack.incentivos.perfil.dto.PerfilIncentivoResponse;
import com.donatrack.incentivos.perfil.service.GestorPerfilesIncentivoService;

@RestController
@RequestMapping("/perfiles-incentivos")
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

    @PreAuthorize(Permisos.SERVICIO)
    @PostMapping("/{idPersona}")
    public PerfilIncentivoResponse crearPerfilIncentivo(
        @PathVariable UUID idPersona
    ) {
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        return construirRespuestaPerfil(
            gestorPerfilesIncentivoService.crearPerfilIncentivo(
                idPersona,
                categoriaInicial,
                categoriaInicial.primeraMision()
            )
        );
    }

    @PreAuthorize(Permisos.SERVICIO)
    @DeleteMapping("/{idPersona}")
    public void eliminarPerfilIncentivo(
        @PathVariable UUID idPersona
    ) {
        gestorPerfilesIncentivoService.eliminarPerfilIncentivo(idPersona);
    }

    @PreAuthorize(Permisos.ADMIN_O_DONANTE_PROPIO)
    @GetMapping("/{idPersona}")
    public PerfilIncentivoResponse getPerfilIncentivo(
        @PathVariable UUID idPersona
    ) {
        return construirRespuestaPerfil(gestorPerfilesIncentivoService.getPerfilIncentivo(idPersona));
    }

    @PreAuthorize(Permisos.ADMIN)
    @GetMapping
    public List<PerfilIncentivoResponse> getPerfilesIncentivos() {
        return gestorPerfilesIncentivoService.getPerfilesIncentivos().stream()
            .map(this::construirRespuestaPerfil)
            .toList();
    }

    @PreAuthorize(Permisos.ADMIN_O_DONANTE_PROPIO)
    @PatchMapping("/{idPersona}/visibilidad-insignias")
    public PerfilIncentivoResponse configurarVisibilidadInsignias(
        @PathVariable UUID idPersona,
        @RequestBody ConfigurarVisibilidadInsigniasRequest request
    ) {
        return construirRespuestaPerfil(
            gestorPerfilesIncentivoService.configurarVisibilidadInsignias(idPersona, request.visible())
        );
    }

    @PreAuthorize(Permisos.ADMIN_O_DONANTE_PROPIO)
    @GetMapping("/{idPersona}/insignias")
    public List<String> getInsignias(
        @PathVariable UUID idPersona
    ) {
        return gestorPerfilesIncentivoService.getInsignias(idPersona);
    }

    private PerfilIncentivoResponse construirRespuestaPerfil(PerfilIncentivo perfil) {
        return new PerfilIncentivoResponse(
            perfil.getIdPersona(),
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
