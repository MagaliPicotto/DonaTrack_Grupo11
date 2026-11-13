package com.donaciones.serviciodonacionesydonantes.foto;

import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Publico;
import java.time.Duration;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;

/**
 * Sirve las fotos sin login (la galería de entregadas es pública). Se suben junto con la donación
 * (POST /donantes/{id}/donaciones) o la recepción (PUT /donaciones-independientes/{id}/foto-recepcion).
 */
@RestController
@Publico
@RequestMapping("/fotos")
public class FotoController {

    private final FotoService fotoService;

    public FotoController(FotoService fotoService) {
        this.fotoService = fotoService;
    }

    @Operation(summary = "Ver la foto de un bien")
    @GetMapping("/bienes/{nombre}")
    public ResponseEntity<Resource> verFotoBien(@PathVariable String nombre) {
        return ver(TipoFoto.BIENES, nombre);
    }

    @Operation(summary = "Ver la foto de recepción de una donación")
    @GetMapping("/recepcion/{nombre}")
    public ResponseEntity<Resource> verFotoRecepcion(@PathVariable String nombre) {
        return ver(TipoFoto.RECEPCION, nombre);
    }

    private ResponseEntity<Resource> ver(TipoFoto tipo, String nombre) {
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(FotoService.tipoContenido(nombre)))
            .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
            .body(new FileSystemResource(fotoService.ruta(tipo, nombre)));
    }
}
