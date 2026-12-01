package com.donaciones.serviciodonacionesydonantes.donaciones.controller;

import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Publico;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Roles;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.UsuarioLogueado;
import com.donaciones.serviciodonacionesydonantes.autorizacion.services.GestorUsuarioActual;
import com.donaciones.serviciodonacionesydonantes.autorizacion.services.VerificadorPropiedad;
import java.util.UUID;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.config.SwaggerExamples;
import com.donaciones.serviciodonacionesydonantes.bien.models.Bien;
import com.donaciones.serviciodonacionesydonantes.bien.models.BienPerecedero;
import com.donaciones.serviciodonacionesydonantes.bien.models.BienUsable;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.services.GestorCategoria;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.ConfirmarEntregaRequest;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.EntregaFallidaRequest;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.IdsDonacionesRequest;
import com.donaciones.serviciodonacionesydonantes.donaciones.jobs.ConsultorRutasListas;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.Donacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EnDeposito;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.ListoParaEntregar;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.TipoEstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.DonacionRegistradaResponse;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.DonacionResponse;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.DonacionResponseMapper;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.EstadoHistorialResponse;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.PaginaResponse;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.OrdenListado;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.FiltroDonaciones;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.RegistrarDonacionRequest;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorRecepcion;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.foto.FotoService;
import com.donaciones.serviciodonacionesydonantes.foto.TipoFoto;
import com.donaciones.serviciodonacionesydonantes.donante.services.DonanteService;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Encoding;
import io.swagger.v3.oas.annotations.media.Schema;

@RestController
public class DonacionesController {

    private final GestorDonaciones gestorDonaciones;
    private final DonanteService donanteService;
    private final GestorCategoria gestorCategoria;
    private final DonacionResponseMapper donacionResponseMapper;
    private final ConsultorRutasListas consultorRutasListas;
    private final FotoService fotoService;
    private final GestorRecepcion gestorRecepcion;
    private final GestorUsuarioActual usuarioActual;
    private final VerificadorPropiedad verificadorPropiedad;

    public DonacionesController(
        GestorDonaciones gestorDonaciones,
        DonanteService donanteService,
        GestorCategoria gestorCategoria,
        DonacionResponseMapper donacionResponseMapper,
        ConsultorRutasListas consultorRutasListas,
        FotoService fotoService,
        GestorRecepcion gestorRecepcion,
        GestorUsuarioActual usuarioActual,
        VerificadorPropiedad verificadorPropiedad
    ) {
        this.gestorDonaciones = gestorDonaciones;
        this.donanteService = donanteService;
        this.gestorCategoria = gestorCategoria;
        this.donacionResponseMapper = donacionResponseMapper;
        this.consultorRutasListas = consultorRutasListas;
        this.fotoService = fotoService;
        this.gestorRecepcion = gestorRecepcion;
        this.usuarioActual = usuarioActual;
        this.verificadorPropiedad = verificadorPropiedad;
    }

    @Roles(Rol.ADMIN)
    @PostMapping("/donaciones-independientes/marcar-listas-para-entregar")
    public ResponseEntity<List<UUID>> consultarRutasListas() {
        return ResponseEntity.ok(consultorRutasListas.consultarRutasListas());
    }

    /**
     * Multipart: la parte "datos" es el JSON de la donación (Content-Type application/json) y las partes
     * foto0, foto1, ... son las fotos opcionales de cada bien, según su posición en datos.bienes.
     * Las fotos se validan y la donación se arma antes de escribir archivos: si algo falla no queda nada guardado.
     */
    @Roles({Rol.ADMIN, Rol.SERVICIO})
    @PostMapping(value = "/donantes/{idDonante}/donaciones", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
        encoding = @Encoding(name = "datos", contentType = MediaType.APPLICATION_JSON_VALUE)
    ))
    public ResponseEntity<DonacionRegistradaResponse> registrarDonacion(
        @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID idDonante,
        @Parameter(description = "Datos de la donación.", content = @Content(
            mediaType = MediaType.APPLICATION_JSON_VALUE,
            examples = @ExampleObject(name = "Donación con bienes", value = SwaggerExamples.REGISTRAR_DONACION)))
        @RequestPart("datos") RegistrarDonacionRequest request,
        @Parameter(hidden = true) MultipartHttpServletRequest multipart
    ) {
        Donante donante = donanteService.buscarPorId(idDonante);
        if (donante.estaDadoDeBaja()) {
            throw new ConflictoException("El donante " + idDonante + " está dado de baja.");
        }
        Map<Integer, MultipartFile> fotos = fotosDeBienes(multipart, request);
        Donacion donacion = construirDonacion(request);
        fotos.forEach((indice, foto) ->
            donacion.getBienes().get(indice).setRutaFoto(fotoService.guardar(TipoFoto.BIENES, foto)));
        donacion.setDonante(donante);
        gestorDonaciones.agregarDonacion(donacion);
        // agregarDonacion actualiza ultimaInteraccion y limpia notificadoPorInactividad: hay que persistirlo.
        donanteService.guardar(donante);

        List<DonacionResponse> donacionesIndependientes = donacion.getSegmentaciones().stream()
            .map(segmento -> donacionResponseMapper.de(segmento))
            .toList();
        DonacionRegistradaResponse respuesta = new DonacionRegistradaResponse(
            donacion.getId(),
            idDonante,
            donacion.getDescripcion(),
            donacionResponseMapper.bienes(donacion.getBienes()),
            donacionesIndependientes
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(respuesta);
    }

    @Roles({Rol.ADMIN, Rol.SERVICIO, Rol.DONANTE})
    @GetMapping("/donantes/{idDonante}/donaciones-independientes")
    public List<DonacionResponse> getDonaciones(
        @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID idDonante,
        @Parameter(example = "2026-01-01") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
        @Parameter(example = "2026-12-31") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
        @Parameter(example = "EN_DEPOSITO") @RequestParam(required = false) TipoEstadoDonacion estado,
        @Parameter(example = "Alimentos") @RequestParam(required = false) String categoria,
        @Parameter(example = "Leche") @RequestParam(required = false) String subcategoria
    ) {
        verificadorPropiedad.exigirDonante(idDonante);
        Donante donante = donanteService.buscarPorId(idDonante);
        return gestorDonaciones.obtenerDonacionesIndependientes(
                donante, fechaDesde, fechaHasta, estado, categoria, subcategoria).stream()
            .map(donacion -> donacionResponseMapper.de(donacion))
            .toList();
    }

    @Publico
    @GetMapping("/donaciones-independientes")
    public PaginaResponse<DonacionResponse> buscarDonaciones(
        @Parameter(example = "ENTREGADO") @RequestParam(required = false) TipoEstadoDonacion estado,
        @Parameter(example = "Alimentos") @RequestParam(required = false) String categoria,
        @Parameter(example = "Leche") @RequestParam(required = false) String subcategoria,
        @Parameter(description = "Donante que hizo la donación.") @RequestParam(required = false) UUID idDonante,
        @Parameter(description = "Entidad a la que se asignó.") @RequestParam(required = false) UUID idEntidad,
        @Parameter(description = "Fecha de registro, desde.", example = "2026-01-01") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
        @Parameter(description = "Fecha de registro, hasta.", example = "2026-12-31") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
        @Parameter(description = "Fecha de entrega, desde. Solo trae entregadas.", example = "2026-10-01") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate entregadaDesde,
        @Parameter(description = "Fecha de entrega, hasta. Solo trae entregadas.", example = "2026-10-31") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate entregadaHasta,
        @Parameter(description = "Solo estas donaciones (separadas por coma). Lo usa el mapa al tocar una entrega.") @RequestParam(required = false) List<UUID> ids,
        @Parameter(description = "Fecha de vencimiento, desde (inclusive).", example = "2026-12-01") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate vencimientoDesde,
        @Parameter(description = "Fecha de vencimiento, hasta (inclusive).", example = "2026-12-31") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate vencimientoHasta,
        @Parameter(description = "true: solo las que no vencen; false: solo las que tienen vencimiento.") @RequestParam(required = false) Boolean sinVencimiento,
        @Parameter(description = "Ordenar por: fecha, descripcion, categoria, vencimiento o estado. Por defecto, las más nuevas primero.") @RequestParam(required = false) String orden,
        @Parameter(description = "asc o desc.") @RequestParam(required = false) String direccion,
        @Parameter(description = "Número de página, empieza en 0.") @RequestParam(defaultValue = "0") int pagina,
        @Parameter(description = "Elementos por página (1 a 100).") @RequestParam(defaultValue = "20") int tamanio
    ) {
        PaginaResponse.validar(pagina, tamanio);
        // Es público por la landing y el mapa: sin ser admin (u otro servicio) solo se ven las donaciones entregadas.
        if (!puedeVerTodasLasDonaciones()) {
            estado = TipoEstadoDonacion.ENTREGADO;
        }
        FiltroDonaciones filtro = new FiltroDonaciones(
            idDonante, idEntidad, estado, categoria, subcategoria, fechaDesde, fechaHasta, entregadaDesde, entregadaHasta, ids,
            vencimientoDesde, vencimientoHasta, sinVencimiento, OrdenListado.de(orden, direccion));
        boolean conDonante = puedeVerTodasLasDonaciones();
        List<DonacionResponse> contenido = gestorDonaciones.buscarDonacionesIndependientes(filtro, pagina, tamanio).stream()
            .map(donacion -> donacionResponseMapper.de(donacion))
            // El nombre del donante solo lo ven el admin y los servicios (el listado es público para la landing).
            .map(respuesta -> conDonante ? respuesta : respuesta.sinNombreDonante())
            .toList();
        return PaginaResponse.de(contenido, pagina, tamanio, gestorDonaciones.contarDonacionesIndependientes(filtro));
    }

    @Roles({Rol.ADMIN, Rol.SERVICIO, Rol.DONANTE, Rol.ENTIDAD_BENEFICIARIA})
    @GetMapping("/donaciones-independientes/{id}")
    public DonacionResponse getDonacionIndependiente(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id) {
        verificadorPropiedad.exigirParticipanteDeDonacionIndependiente(id);
        DonacionIndependiente donacion = gestorDonaciones.buscarDonacionIndependiente(id);
        return donacionResponseMapper.de(donacion);
    }

    /**
     * La entidad confirma que recibió la donación, con la foto (obligatoria, JPG/PNG/WEBP hasta 5 MB) en la
     * parte "archivo". Se confirma la entrega completa en logística: si llevaba varias donaciones, todas pasan
     * a ENTREGADO. Devuelve sus ids. 409 si la donación no está en traslado; 502 si logística falla.
     */
    @Roles({Rol.ADMIN, Rol.ENTIDAD_BENEFICIARIA})
    @PostMapping(value = "/donaciones-independientes/{id}/recepcion", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public List<UUID> confirmarRecepcion(
        @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id,
        @RequestPart("archivo") MultipartFile archivo
    ) {
        verificadorPropiedad.exigirEntidadDeDonacionIndependiente(id);
        return gestorRecepcion.confirmar(id, archivo);
    }

    /**
     * La entidad informa que no recibió la donación. En logística la entrega queda NO_RECIBIDA y las donaciones
     * pasan a ENTREGA_FALLIDA con la justificación, hasta que un administrador la devuelva al depósito
     * (POST /donaciones-independientes/{id}/devolver-al-deposito). Devuelve sus ids. 409 si no está en traslado.
     */
    @Roles({Rol.ADMIN, Rol.ENTIDAD_BENEFICIARIA})
    @PostMapping("/donaciones-independientes/{id}/no-recibida")
    public List<UUID> informarNoRecibida(
        @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id,
        @RequestBody NoRecibidaRequest request
    ) {
        verificadorPropiedad.exigirEntidadDeDonacionIndependiente(id);
        return gestorRecepcion.informarNoRecibida(id, request == null ? null : request.justificacion());
    }

    /**
     * Revisión de la persona administradora (E3): devuelve al depósito una entrega no recibida. En logística vuelve
     * a pendiente (entra en la próxima ruta) y sus donaciones vuelven a ASIGNADO. Las entregas a revisar se listan
     * con GET /donaciones-independientes?estado=ENTREGA_FALLIDA. 409 si no está en entrega fallida.
     */
    @Roles(Rol.ADMIN)
    @PostMapping("/donaciones-independientes/{id}/devolver-al-deposito")
    public List<UUID> devolverAlDeposito(
        @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id
    ) {
        return gestorRecepcion.devolverAlDeposito(id);
    }

    private boolean puedeVerTodasLasDonaciones() {
        UsuarioLogueado usuario = usuarioActual.obtener();
        return usuario != null && (usuario.getRol() == Rol.ADMIN || usuario.getRol() == Rol.SERVICIO);
    }

    public record NoRecibidaRequest(@Schema(example = "Tocamos timbre pero nadie respondió") String justificacion) {
    }

    /** Fotos foto0, foto1, ... ya validadas, por índice de bien. 400 si alguna no corresponde a un bien. */
    private Map<Integer, MultipartFile> fotosDeBienes(MultipartHttpServletRequest multipart, RegistrarDonacionRequest request) {
        int cantidadBienes = request.bienes() == null ? 0 : request.bienes().size();
        Map<Integer, MultipartFile> fotos = new HashMap<>();
        multipart.getFileMap().forEach((parte, archivo) -> {
            if (!parte.matches("foto\\d+")) {
                return;
            }
            int indice = Integer.parseInt(parte.substring(4));
            if (indice >= cantidadBienes) {
                throw new SolicitudInvalidaException("La parte " + parte + " no corresponde a ningún bien.");
            }
            fotoService.validar(archivo);
            fotos.put(indice, archivo);
        });
        return fotos;
    }

    /** Cambia la descripción general de la donación (los bienes no se modifican). 409 si está dada de baja. */
    @Roles(Rol.ADMIN)
    @PutMapping("/donaciones/{id}")
    public ResponseEntity<Void> modificarDonacion(
        @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id,
        @RequestBody ModificarDonacionRequest request
    ) {
        String descripcion = request == null || request.descripcion() == null ? null : request.descripcion().trim();
        if (descripcion == null || descripcion.isEmpty() || descripcion.length() > 50) {
            throw new SolicitudInvalidaException("La descripción es obligatoria y puede tener hasta 50 caracteres.");
        }
        gestorDonaciones.modificarDescripcion(id, descripcion);
        return ResponseEntity.ok().build();
    }

    public record ModificarDonacionRequest(@Schema(example = "Donación de alimentos") String descripcion) {
    }

    /**
     * Baja lógica de una donación (la original, con id de GET /donantes/{id}/donaciones). Sus donaciones independientes
     * dejan de listarse y de asignarse. Solo si todas siguen en depósito; si no, 409.
     */
    @Roles(Rol.ADMIN)
    @DeleteMapping("/donaciones/{id}")
    public ResponseEntity<Void> darDeBajaDonacion(
        @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id
    ) {
        gestorDonaciones.darDeBajaDonacion(id);
        return ResponseEntity.noContent().build();
    }

    @Roles({Rol.ADMIN, Rol.DONANTE, Rol.ENTIDAD_BENEFICIARIA})
    @GetMapping("/donaciones-independientes/{id}/historial")
    public List<EstadoHistorialResponse> getHistorial(
        @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id
    ) {
        verificadorPropiedad.exigirParticipanteDeDonacionIndependiente(id);
        return gestorDonaciones.historialDeEstados(id).stream()
            .map(EstadoHistorialResponse::de)
            .toList();
    }


    @Roles(Rol.ADMIN)
    @PatchMapping("/donaciones-independientes/{id}/vencida")
    public ResponseEntity<Void> marcarVencida(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id) {
        DonacionIndependiente donacion = gestorDonaciones.buscarDonacionIndependiente(id);

        if (!(donacion.estadoActual() instanceof EnDeposito enDeposito)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La donación no está en depósito.");
        }

        enDeposito.marcarVencido(donacion);
        gestorDonaciones.guardar(donacion);
        return ResponseEntity.ok().build();
    }

    @Roles({Rol.ADMIN, Rol.CHOFER})
    @PatchMapping("/donaciones-independientes/en-traslado")
    public ResponseEntity<Void> iniciarTraslado(@RequestBody IdsDonacionesRequest request) {
        for (UUID id : request.ids()) {
            DonacionIndependiente donacion = gestorDonaciones.buscarDonacionIndependiente(id);

            if (donacion.estadoActual() instanceof ListoParaEntregar listoParaEntregar) {
                listoParaEntregar.iniciarTraslado(donacion);
                gestorDonaciones.guardar(donacion);
            }
        }

        return ResponseEntity.ok().build();
    }

    @Roles(Rol.ADMIN)
    @PatchMapping("/donaciones-independientes/entregadas")
    public ResponseEntity<Void> confirmarEntrega(@RequestBody ConfirmarEntregaRequest request) {
        gestorDonaciones.confirmarEntrega(request.ids(), request.patenteCamion());
        return ResponseEntity.ok().build();
    }

    @Roles(Rol.ADMIN)
    @PatchMapping("/donaciones-independientes/entrega-fallida")
    public ResponseEntity<Void> marcarEntregaFallida(@RequestBody EntregaFallidaRequest request) {
        gestorDonaciones.marcarEntregaFallida(request.ids(), request.justificacion());
        return ResponseEntity.ok().build();
    }

    private Donacion construirDonacion(RegistrarDonacionRequest request) {
        PersonaHumana representante = null;
        if (request.representante() != null) {
            representante = donanteService.buscarRepresentantePorDocumento(
                request.representante().tipoDocumento(),
                request.representante().numeroDocumento()
            );
            if (representante == null) {
                throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No existe una persona humana o representante con el documento indicado"
                );
            }
        }

        List<Bien> bienes = request.bienes() == null
            ? new ArrayList<>()
            : request.bienes().stream().map(this::construirBien).toList();

        return new Donacion(
            null,
            representante,
            request.descripcion(),
            bienes,
            new ArrayList<>()
        );
    }

    private Bien construirBien(RegistrarDonacionRequest.BienRequest bienRequest) {
        Subcategoria subcategoria = gestorCategoria.buscarSubcategoriaPorNombre(bienRequest.subcategoria());
        validarCantidad(subcategoria, bienRequest.cantidad());

        return switch (bienRequest.tipoBien()) {
            case PERECEDERO -> new BienPerecedero(
                subcategoria,
                bienRequest.descripcion(),
                bienRequest.cantidad(),
                null,
                bienRequest.fechaVencimiento()
            );
            case USABLE -> new BienUsable(
                subcategoria,
                bienRequest.descripcion(),
                bienRequest.cantidad(),
                null,
                bienRequest.usado()
            );
        };
    }

    private void validarCantidad(Subcategoria subcategoria, Float cantidad) {
        if (cantidad == null || subcategoria == null || subcategoria.getUnidadMedida() == null
                || !subcategoria.getUnidadMedida().admiteCantidad(cantidad)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La cantidad debe ser positiva y entera para la unidad UNIDAD"
            );
        }
    }

}
