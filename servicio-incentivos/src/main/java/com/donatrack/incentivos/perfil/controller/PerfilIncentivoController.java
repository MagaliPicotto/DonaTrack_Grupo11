package com.donatrack.incentivos.perfil.controller;

import com.donatrack.incentivos.autorizacion.anotaciones.Roles;
import com.donatrack.incentivos.autorizacion.dominio.Rol;
import com.donatrack.incentivos.autorizacion.service.VerificadorPropiedad;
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
    private final VerificadorPropiedad verificadorPropiedad;

    public PerfilIncentivoController(
        GestorPerfilesIncentivoService gestorPerfilesIncentivoService,
        CatalogoMisiones catalogoMisiones,
        VerificadorPropiedad verificadorPropiedad
    ) {
        this.gestorPerfilesIncentivoService = gestorPerfilesIncentivoService;
        this.catalogoMisiones = catalogoMisiones;
        this.verificadorPropiedad = verificadorPropiedad;
    }

    @Roles(Rol.SERVICIO)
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

    @Roles(Rol.SERVICIO)
    @DeleteMapping("/{idPersona}")
    public void eliminarPerfilIncentivo(
        @PathVariable UUID idPersona
    ) {
        gestorPerfilesIncentivoService.eliminarPerfilIncentivo(idPersona);
    }

    @Roles({ Rol.ADMIN, Rol.DONANTE })
    @GetMapping("/{idPersona}")
    public PerfilIncentivoResponse getPerfilIncentivo(
        @PathVariable UUID idPersona
    ) {
        verificadorPropiedad.exigirPersona(idPersona);
        return construirRespuestaPerfil(gestorPerfilesIncentivoService.getPerfilIncentivo(idPersona));
    }

    @Roles(Rol.ADMIN)
    @GetMapping
    public List<PerfilIncentivoResponse> getPerfilesIncentivos() {
        return gestorPerfilesIncentivoService.getPerfilesIncentivos().stream()
            .map(this::construirRespuestaPerfil)
            .toList();
    }

    @Roles({ Rol.ADMIN, Rol.DONANTE })
    @PatchMapping("/{idPersona}/visibilidad-insignias")
    public PerfilIncentivoResponse configurarVisibilidadInsignias(
        @PathVariable UUID idPersona,
        @RequestBody ConfigurarVisibilidadInsigniasRequest request
    ) {
        verificadorPropiedad.exigirPersona(idPersona);
        return construirRespuestaPerfil(
            gestorPerfilesIncentivoService.configurarVisibilidadInsignias(idPersona, request.visible())
        );
    }

    @Roles({ Rol.ADMIN, Rol.DONANTE })
    @GetMapping("/{idPersona}/insignias")
    public List<String> getInsignias(
        @PathVariable UUID idPersona
    ) {
        verificadorPropiedad.exigirPersona(idPersona);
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
