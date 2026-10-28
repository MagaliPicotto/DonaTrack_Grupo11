package com.donatrack.incentivos.difusiones.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.donatrack.incentivos.config.AppProperties;
import com.donatrack.incentivos.config.ServicioDifusionesProperties;
import com.donatrack.incentivos.difusiones.dominio.PublicacionHito;
import com.donatrack.incentivos.difusiones.dto.CallbackPublicacionRequest;
import com.donatrack.incentivos.difusiones.dto.ImagenSubidaResponse;
import com.donatrack.incentivos.difusiones.dto.PublicacionHitoResponse;
import com.donatrack.incentivos.difusiones.service.GestorDifusiones;

@RestController
@RequestMapping("/difusiones")
public class DifusionesController {

    private final GestorDifusiones gestorDifusiones;
    private final ServicioDifusionesProperties difusionesProperties;
    private final AppProperties appProperties;

    public DifusionesController(
        GestorDifusiones gestorDifusiones,
        ServicioDifusionesProperties difusionesProperties,
        AppProperties appProperties
    ) {
        this.gestorDifusiones = gestorDifusiones;
        this.difusionesProperties = difusionesProperties;
        this.appProperties = appProperties;
    }

    @GetMapping
    public List<PublicacionHitoResponse> listarPublicaciones() {
        return gestorDifusiones.getHitos().stream()
            .map(this::construirRespuesta)
            .toList();
    }

    @PostMapping(value = "/{numeroPublicacion}/imagen", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImagenSubidaResponse subirImagen(
        @PathVariable int numeroPublicacion,
        @RequestPart("data") MultipartFile data
    ) throws IOException {
        if (data == null || data.isEmpty()) {
            throw new IllegalArgumentException("Debe enviarse una imagen en el campo 'data'.");
        }

        String extension = obtenerExtension(data.getOriginalFilename());
        Path directorio = Paths.get(obtenerUploadDir()).toAbsolutePath().normalize();
        Files.createDirectories(directorio);

        String nombreArchivo = "publicacion-" + numeroPublicacion + extension;
        Path destino = directorio.resolve(nombreArchivo);
        Files.copy(data.getInputStream(), destino, StandardCopyOption.REPLACE_EXISTING);

        String imagenUrl = appProperties.getBaseUrlPublic() + "/difusiones/imagenes/" + nombreArchivo;
        gestorDifusiones.registrarImagenGenerada(numeroPublicacion, imagenUrl);
        return new ImagenSubidaResponse(imagenUrl);
    }

    @GetMapping("/imagenes/{nombreArchivo}")
    public ResponseEntity<Resource> obtenerImagen(@PathVariable String nombreArchivo) throws IOException {
        Path archivo = Paths.get(obtenerUploadDir()).toAbsolutePath().normalize().resolve(nombreArchivo).normalize();
        Resource resource = new UrlResource(archivo.toUri());
        if (!resource.exists()) {
            throw new IllegalArgumentException("No existe la imagen solicitada.");
        }

        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + nombreArchivo + "\"")
            .contentType(MediaType.IMAGE_PNG)
            .body(resource);
    }

    @PostMapping("/callback-publicacion")
    public PublicacionHitoResponse callbackPublicacion(@RequestBody CallbackPublicacionRequest request) {
        return construirRespuesta(gestorDifusiones.registrarResultadoPublicacion(
            request.numeroPublicacion(),
            request.urlPublicacion(),
            request.estado(),
            request.mensajeError()
        ));
    }

    private PublicacionHitoResponse construirRespuesta(PublicacionHito publicacion) {
        return new PublicacionHitoResponse(
            publicacion.getNumero(),
            publicacion.getPerfil() == null || publicacion.getPerfil().getDocumento() == null || publicacion.getPerfil().getDocumento().getTipo() == null
                ? null
                : publicacion.getPerfil().getDocumento().getTipo().name(),
            publicacion.getPerfil() == null || publicacion.getPerfil().getDocumento() == null
                ? null
                : publicacion.getPerfil().getDocumento().getDetalle(),
            publicacion.getMision() == null ? null : publicacion.getMision().getDescripcion(),
            publicacion.getInsignia() == null ? null : publicacion.getInsignia().getTextoDescriptivo(),
            publicacion.getRedSocial() == null ? null : publicacion.getRedSocial().name(),
            publicacion.getTextoPromptImagen(),
            publicacion.getDescripcionPublicacion(),
            publicacion.getImagenGeneradaUrl(),
            publicacion.getUrlPublicacion(),
            publicacion.getEstado() == null ? null : publicacion.getEstado().name(),
            publicacion.getFechaCreacion() == null ? null : publicacion.getFechaCreacion().toString(),
            publicacion.getFechaPublicacion() == null ? null : publicacion.getFechaPublicacion().toString(),
            publicacion.getMensajeError()
        );
    }

    private String obtenerUploadDir() {
        if (difusionesProperties.getUploadDir() == null || difusionesProperties.getUploadDir().isBlank()) {
            return "uploads/difusiones";
        }
        return difusionesProperties.getUploadDir();
    }

    private String obtenerExtension(String nombreOriginal) {
        String limpio = StringUtils.hasText(nombreOriginal) ? nombreOriginal : "imagen.png";
        int ultimoPunto = limpio.lastIndexOf('.');
        if (ultimoPunto < 0) {
            return ".png";
        }
        return limpio.substring(ultimoPunto);
    }
}
