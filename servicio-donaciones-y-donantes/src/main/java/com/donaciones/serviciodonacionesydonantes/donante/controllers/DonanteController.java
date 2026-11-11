package com.donaciones.serviciodonacionesydonantes.donante.controllers;

import java.util.UUID;
import java.io.IOException;
import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.donaciones.serviciodonacionesydonantes.config.DelDonante;
import com.donaciones.serviciodonacionesydonantes.config.SoloAdminOServicio;
import com.donaciones.serviciodonacionesydonantes.config.SwaggerExamples;
import com.donaciones.serviciodonacionesydonantes.donante.dto.CambiarContacto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaDonanteResponseDTO;
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaHumanaResponseDTO;
import com.donaciones.serviciodonacionesydonantes.donante.jobs.ValidadorInactividad;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.donante.services.DonanteService;
import com.donaciones.serviciodonacionesydonantes.donante.services.ImportacionDonantesService;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.persona.services.PersonaActualService;
import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoContacto;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;

@RestController
@RequestMapping("/donantes")
public class DonanteController {

    private final DonanteService donanteService;
    private final ImportacionDonantesService importacionDonantesService;
    private final ValidadorInactividad validadorInactividad;
    private final PersonaActualService personaActualService;

    public DonanteController(DonanteService donanteService,
            ImportacionDonantesService importacionDonantesService,
            ValidadorInactividad validadorInactividad,
            PersonaActualService personaActualService) {
        this.donanteService = donanteService;
        this.importacionDonantesService = importacionDonantesService;
        this.validadorInactividad = validadorInactividad;
        this.personaActualService = personaActualService;
    }

    @SoloAdminOServicio
    @PostMapping("/validar-inactividad")
    public ResponseEntity<Void> validarInactividad() {
        validadorInactividad.validarDonantes();
        return ResponseEntity.ok().build();
    }

    // — ABM básico —

    @PostMapping
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = {
            @ExampleObject(name = "Persona humana", value = SwaggerExamples.DONANTE_HUMANA),
            @ExampleObject(name = "Persona jurídica", value = SwaggerExamples.DONANTE_JURIDICA)
        }
    ))
    public ResponseEntity<UUID> crear(@RequestBody CrearDonanteDTO request) {
        // Un usuario se vincula a sí mismo. Un admin o un servicio dan de alta donantes de otra persona.
        String idUsuario = personaActualService.idUsuarioAVincular()
            .map(id -> {
                personaActualService.exigirSinPersona(id);
                return id;
            })
            .orElse(null);
        UUID id = donanteService.crear(request, idUsuario);
        if (id == null) {
            return ResponseEntity.status(409).build();
        }
        return ResponseEntity.status(201).body(id);
    }

    @DelDonante
    @PutMapping("/{id}")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Persona humana", value = SwaggerExamples.DONANTE_HUMANA_MODIFICACION)
    ))
    public ResponseEntity<Void> modificar(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id,
            @RequestBody CrearDonanteDTO request) {
        donanteService.modificar(id, request);
        return ResponseEntity.ok().build();
    }

    @SoloAdminOServicio
    @GetMapping
    public ResponseEntity<List<Donante>> listar() {
        return ResponseEntity.ok(donanteService.listar());
    }

    // — Búsquedas —

    @SoloAdminOServicio
    @GetMapping("/personas-humanas")
    public ResponseEntity<PersonaHumanaResponseDTO> buscarPersonaHumanaPorDocumento(
            @Parameter(example = "40111222") @RequestParam String documento) {
        return ResponseEntity.ok(donanteService.buscarPersonaHumanaPorDocumento(documento));
    }

    @DelDonante
    @GetMapping("/{id}/persona")
    public ResponseEntity<PersonaDonanteResponseDTO> buscarPersonaDonante(
            @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id) {
        return ResponseEntity.ok(donanteService.buscarPersonaDonante(id));
    }

    @DelDonante
    @GetMapping("/{id}")
    public ResponseEntity<Donante> buscarPorId(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id) {
        return ResponseEntity.ok(donanteService.buscarPorId(id));
    }

    // — Contactos —

    @DelDonante
    @PostMapping("/{id}/contactos")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Contacto WhatsApp", value = SwaggerExamples.CONTACTO)
    ))
    public ResponseEntity<Void> agregarContacto(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id,
            @RequestBody Contacto contacto) {
        if (!donanteService.agregarContacto(id, contacto)) {
            return ResponseEntity.status(409).build();
        }
        return ResponseEntity.ok().build();
    }

    @DelDonante
    @DeleteMapping("/{id}/contactos/{tipoContacto}")
    public ResponseEntity<Void> eliminarContacto(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id,
            @Parameter(example = "WHATSAPP") @PathVariable TipoContacto tipoContacto) {
        donanteService.eliminarContacto(id, tipoContacto);
        return ResponseEntity.ok().build();
    }

    @DelDonante
    @PatchMapping("/{id}/contacto-predeterminado")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Contacto mail", value = SwaggerExamples.CAMBIAR_CONTACTO)
    ))
    public ResponseEntity<Void> cambiarContactoPredeterminado(
            @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id,
            @RequestBody CambiarContacto request) {
        try {
            donanteService.cambiarContactoPredeterminado(id, request.tipo());
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // — Dirección —

    @DelDonante
    @PatchMapping("/{id}/direccion")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Dirección", value = SwaggerExamples.DIRECCION)
    ))
    public ResponseEntity<Void> actualizarDireccion(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id,
            @RequestBody Direccion direccion) {
        donanteService.actualizarDireccion(id, direccion);
        return ResponseEntity.ok().build();
    }

    // — Importación —

    @SoloAdminOServicio
    @PostMapping( value = "/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
public ResponseEntity<String> importar(
       // @Parameter(example = "donantes.csv")
        @RequestParam("archivo") MultipartFile archivo
) throws IOException {

    return ResponseEntity.ok(
            importacionDonantesService.importarArchivo(archivo)
    );
}
}
