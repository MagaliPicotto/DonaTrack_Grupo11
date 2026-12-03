package com.donaciones.serviciodonacionesydonantes.foto;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;

/**
 * Guarda y sirve las fotos de donaciones, con una subcarpeta por tipo (fotosBienes y fotosRecepcion).
 * En la base solo queda el nombre del archivo. En Docker la carpeta es el volumen fotos_data.
 */
@Service
public class FotoService {

    private static final Logger log = LoggerFactory.getLogger(FotoService.class);

    static final long TAMANIO_MAXIMO = 5L * 1024 * 1024;

    private static final Map<String, String> EXTENSIONES = Map.of(
        "image/jpeg", ".jpg",
        "image/png", ".png",
        "image/webp", ".webp");

    // Solo nombres generados por este servicio: evita leer archivos fuera de la carpeta.
    private static final Pattern NOMBRE_VALIDO = Pattern.compile("[0-9a-f\\-]{36}\\.(jpg|png|webp)");

    private final Path directorio;

    public FotoService(@Value("${app.fotos.dir}") String directorio) {
        this.directorio = Paths.get(directorio).toAbsolutePath().normalize();
    }

    /** 400 si el archivo está vacío, no es JPG/PNG/WEBP o supera los 5 MB. No escribe nada. */
    public void validar(MultipartFile archivo) {
        extension(archivo);
    }

    /** Valida y guarda la imagen. Devuelve el nombre con el que quedó. */
    public String guardar(TipoFoto tipo, MultipartFile archivo) {
        String nombre = UUID.randomUUID() + extension(archivo);
        Path carpeta = carpeta(tipo);
        try (InputStream contenido = archivo.getInputStream()) {
            Files.createDirectories(carpeta);
            Files.copy(contenido, carpeta.resolve(nombre));
        } catch (IOException e) {
            log.error("No se pudo guardar la foto de tipo {}: {}", tipo, e.getClass().getSimpleName());
            throw new IllegalStateException("No se pudo guardar la foto", e);
        }
        log.info("Foto subida: tipo={}, nombre={}, bytes={}", tipo, nombre, archivo.getSize());
        return nombre;
    }

    /** Borra una foto guardada (por ejemplo, si después falló la operación que la usaba). No falla si no existe. */
    public void borrar(TipoFoto tipo, String nombre) {
        if (nombre == null || !NOMBRE_VALIDO.matcher(nombre).matches()) {
            return;
        }
        try {
            Files.deleteIfExists(carpeta(tipo).resolve(nombre));
            log.info("Foto borrada: tipo={}, nombre={}", tipo, nombre);
        } catch (IOException e) {
            // Queda un archivo sin usar: no afecta a los datos.
            log.warn("No se pudo borrar la foto {} de tipo {}: queda sin usar", nombre, tipo);
        }
    }

    /** Ruta del archivo. 404 si el nombre no es válido o la foto no existe. */
    public Path ruta(TipoFoto tipo, String nombre) {
        if (nombre == null || !NOMBRE_VALIDO.matcher(nombre).matches()
                || !Files.isRegularFile(carpeta(tipo).resolve(nombre))) {
            throw new NoEncontradoException("No existe la foto " + nombre);
        }
        return carpeta(tipo).resolve(nombre);
    }

    public static String tipoContenido(String nombre) {
        if (nombre.endsWith(".png")) {
            return "image/png";
        }
        if (nombre.endsWith(".webp")) {
            return "image/webp";
        }
        return "image/jpeg";
    }

    private String extension(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new SolicitudInvalidaException("La foto está vacía.");
        }
        String extension = EXTENSIONES.get(archivo.getContentType());
        if (extension == null) {
            throw new SolicitudInvalidaException("La foto debe ser JPG, PNG o WEBP.");
        }
        if (archivo.getSize() > TAMANIO_MAXIMO) {
            throw new SolicitudInvalidaException("La foto no puede superar los 5 MB.");
        }
        return extension;
    }

    private Path carpeta(TipoFoto tipo) {
        return this.directorio.resolve(tipo.carpeta());
    }
}
