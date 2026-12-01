package com.donaciones.serviciodonacionesydonantes.donante.controllers;

import com.donaciones.serviciodonacionesydonantes.registro.services.GestorRegistro;
import com.donaciones.serviciodonacionesydonantes.autorizacion.services.VerificadorPropiedad;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Roles;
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

import com.donaciones.serviciodonacionesydonantes.config.SwaggerExamples;
import com.donaciones.serviciodonacionesydonantes.donante.dto.ResultadoImportacionResponse;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.OrdenListado;
import com.donaciones.serviciodonacionesydonantes.donante.dto.CambiarContacto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.PaginaResponse;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.FiltroDonaciones;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DonanteDetalleResponse;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DonanteResponseDTO;
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaDonanteResponseDTO;
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaHumanaResponseDTO;
import com.donaciones.serviciodonacionesydonantes.donante.jobs.ValidadorInactividad;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.donante.services.DonanteService;
import com.donaciones.serviciodonacionesydonantes.donante.services.ImportacionDonantesService;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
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
    private final GestorDonaciones gestorDonaciones;
    private final VerificadorPropiedad verificadorPropiedad;
    private final GestorRegistro gestorRegistro;

    public DonanteController(DonanteService donanteService,
            ImportacionDonantesService importacionDonantesService,
            ValidadorInactividad validadorInactividad,
            GestorDonaciones gestorDonaciones,
            VerificadorPropiedad verificadorPropiedad,
            GestorRegistro gestorRegistro) {
        this.donanteService = donanteService;
        this.importacionDonantesService = importacionDonantesService;
        this.validadorInactividad = validadorInactividad;
        this.gestorDonaciones = gestorDonaciones;
        this.verificadorPropiedad = verificadorPropiedad;
        this.gestorRegistro = gestorRegistro;
    }

    @Roles(Rol.ADMIN)
    @PostMapping("/validar-inactividad")
    public ResponseEntity<Void> validarInactividad() {
        validadorInactividad.validarDonantes();
        return ResponseEntity.ok().build();
    }

    // — ABM básico —

    @Roles({Rol.ADMIN, Rol.SERVICIO})
    @PostMapping
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = {
            @ExampleObject(name = "Persona humana", value = SwaggerExamples.DONANTE_HUMANA),
            @ExampleObject(name = "Persona jurídica", value = SwaggerExamples.DONANTE_JURIDICA)
        }
    ))
    public ResponseEntity<UUID> crear(@RequestBody CrearDonanteDTO request,
            @Parameter(description = "true: alta en el depósito por una persona administradora (R15); se le crea el "
                + "usuario con una contraseña temporal que le llega por mail. false (por defecto): el donante queda sin "
                + "usuario (por ejemplo, el seed).")
            @RequestParam(defaultValue = "false") boolean conUsuario) {
        if (conUsuario) {
            return ResponseEntity.status(201).body(gestorRegistro.registrarDonante(request, null));
        }
        UUID id = donanteService.crear(request, null);
        if (id == null) {
            return ResponseEntity.status(409).build();
        }
        return ResponseEntity.status(201).body(id);
    }

    @Roles({Rol.ADMIN, Rol.DONANTE})
    @PutMapping("/{id}")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Persona humana", value = SwaggerExamples.DONANTE_HUMANA_MODIFICACION)
    ))
    public ResponseEntity<Void> modificar(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id,
            @RequestBody CrearDonanteDTO request) {
        verificadorPropiedad.exigirDonante(id);
        donanteService.modificar(id, request);
        return ResponseEntity.ok().build();
    }

    @Roles({Rol.ADMIN, Rol.SERVICIO})
    @GetMapping
    public PaginaResponse<DonanteResponseDTO> listar(
            @Parameter(description = "Busca en nombre, apellido, razón social y número de documento (coincidencia parcial).",
                example = "ana") @RequestParam(required = false) String q,
            @Parameter(description = "HUMANA o JURIDICA.", example = "HUMANA") @RequestParam(required = false) String tipo,
            @Parameter(description = "activos (por defecto), bajas o todos.") @RequestParam(required = false) String estado,
            @Parameter(description = "Ordenar por: nombre (por defecto), documento, tipo o baja.") @RequestParam(required = false) String orden,
            @Parameter(description = "asc o desc.") @RequestParam(required = false) String direccion,
            @Parameter(description = "Número de página, empieza en 0.") @RequestParam(defaultValue = "0") int pagina,
            @Parameter(description = "Elementos por página (1 a 100).") @RequestParam(defaultValue = "20") int tamanio) {
        PaginaResponse.validar(pagina, tamanio);
        List<DonanteResponseDTO> contenido = donanteService.listarPagina(q, tipo, estado, OrdenListado.de(orden, direccion), pagina, tamanio).stream()
            .map(donante -> DonanteResponseDTO.de(donante, gestorDonaciones.contarDonacionesIndependientes(
                new FiltroDonaciones(donante.getId(), null, null, null, null, null, null, null, null, null))))
            .toList();
        return PaginaResponse.de(contenido, pagina, tamanio, donanteService.contar(q, tipo, estado));
    }

    // — Búsquedas —

    @Roles(Rol.ADMIN)
    @GetMapping("/personas-humanas")
    public ResponseEntity<PersonaHumanaResponseDTO> buscarPersonaHumanaPorDocumento(
            @Parameter(example = "40111222") @RequestParam String documento) {
        return ResponseEntity.ok(donanteService.buscarPersonaHumanaPorDocumento(documento));
    }

    @Roles({Rol.ADMIN, Rol.SERVICIO, Rol.DONANTE})
    @GetMapping("/{id}/persona")
    public ResponseEntity<PersonaDonanteResponseDTO> buscarPersonaDonante(
            @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id) {
        verificadorPropiedad.exigirDonante(id);
        return ResponseEntity.ok(donanteService.buscarPersonaDonante(id));
    }

    /** Baja lógica: deja de listarse y no recibe donaciones nuevas; conserva su historial. 409 si ya estaba dado de baja. */
    @Roles(Rol.ADMIN)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> darDeBaja(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id) {
        donanteService.darDeBaja(id);
        return ResponseEntity.noContent().build();
    }

    /** Deshace la baja: vuelve a listarse, puede donar e iniciar sesión. 409 si no estaba dado de baja. */
    @Roles(Rol.ADMIN)
    @PatchMapping("/{id}/reactivar")
    public ResponseEntity<Void> reactivar(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id) {
        donanteService.reactivar(id);
        return ResponseEntity.noContent().build();
    }

    @Roles({Rol.ADMIN, Rol.DONANTE})
    @GetMapping("/{id}")
    public ResponseEntity<DonanteDetalleResponse> buscarPorId(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id) {
        verificadorPropiedad.exigirDonante(id);
        return ResponseEntity.ok(DonanteDetalleResponse.de(donanteService.buscarPorId(id)));
    }

    // — Contactos —

    @Roles({Rol.ADMIN, Rol.DONANTE})
    @PostMapping("/{id}/contactos")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Contacto WhatsApp", value = SwaggerExamples.CONTACTO)
    ))
    public ResponseEntity<Void> agregarContacto(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id,
            @RequestBody Contacto contacto) {
        verificadorPropiedad.exigirDonante(id);
        if (!donanteService.agregarContacto(id, contacto)) {
            return ResponseEntity.status(409).build();
        }
        return ResponseEntity.ok().build();
    }

    @Roles({Rol.ADMIN, Rol.DONANTE})
    @DeleteMapping("/{id}/contactos/{tipoContacto}")
    public ResponseEntity<Void> eliminarContacto(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id,
            @Parameter(example = "WHATSAPP") @PathVariable TipoContacto tipoContacto) {
        verificadorPropiedad.exigirDonante(id);
        donanteService.eliminarContacto(id, tipoContacto);
        return ResponseEntity.ok().build();
    }

    @Roles({Rol.ADMIN, Rol.DONANTE})
    @PatchMapping("/{id}/contacto-predeterminado")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Contacto mail", value = SwaggerExamples.CAMBIAR_CONTACTO)
    ))
    public ResponseEntity<Void> cambiarContactoPredeterminado(
            @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id,
            @RequestBody CambiarContacto request) {
        verificadorPropiedad.exigirDonante(id);
        try {
            donanteService.cambiarContactoPredeterminado(id, request.tipo());
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // — Dirección —

    @Roles({Rol.ADMIN, Rol.DONANTE})
    @PatchMapping("/{id}/direccion")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Dirección", value = SwaggerExamples.DIRECCION)
    ))
    public ResponseEntity<Void> actualizarDireccion(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id,
            @RequestBody Direccion direccion) {
        verificadorPropiedad.exigirDonante(id);
        donanteService.actualizarDireccion(id, direccion);
        return ResponseEntity.ok().build();
    }

    // — Importación —

    @Roles(Rol.ADMIN)
    @PostMapping( value = "/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
public ResponseEntity<ResultadoImportacionResponse> importar(
       // @Parameter(example = "donantes.csv")
        @RequestParam("archivo") MultipartFile archivo
) throws IOException {

    return ResponseEntity.ok(
            importacionDonantesService.importarArchivo(archivo)
    );
}
}
