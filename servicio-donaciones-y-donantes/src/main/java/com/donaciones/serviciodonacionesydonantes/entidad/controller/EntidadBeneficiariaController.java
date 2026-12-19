package com.donaciones.serviciodonacionesydonantes.entidad.controller;

import com.donaciones.serviciodonacionesydonantes.registro.services.GestorRegistro;
import com.donaciones.serviciodonacionesydonantes.autorizacion.services.VerificadorPropiedad;
import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Publico;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Roles;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.donaciones.dto.OrdenListado;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import com.donaciones.serviciodonacionesydonantes.autorizacion.services.GestorUsuarioActual;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.UsuarioLogueado;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.config.SwaggerExamples;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.DonacionResponse;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.DonacionResponseMapper;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.TipoEstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.FiltroDonaciones;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DireccionDto;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.PaginaResponse;
import com.donaciones.serviciodonacionesydonantes.entidad.dto.EntidadBeneficiariaDto;
import com.donaciones.serviciodonacionesydonantes.entidad.dto.EntidadResponse;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.response.NecesidadResponse;
import com.donaciones.serviciodonacionesydonantes.necesidad.services.GestorNecesidades;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;
import com.donaciones.serviciodonacionesydonantes.persona.models.Documento;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoContacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;

@RestController
@RequestMapping("/entidades")
public class EntidadBeneficiariaController {
    private final GestorEntidadesBeneficiarias gestorEntidadesBeneficiarias;
    private final GestorNecesidades gestorNecesidades;
    private final GestorDonaciones gestorDonaciones;
    private final DonacionResponseMapper donacionResponseMapper;
    private final VerificadorPropiedad verificadorPropiedad;
    private final GestorRegistro gestorRegistro;

    private final GestorUsuarioActual usuarioActual;

    /** estado de la API (activas, bajas o todas) → filtro. Las dadas de baja solo las ve el admin (o un servicio). */
    private Boolean bajas(String estado) {
        if (estado == null || estado.isBlank() || estado.equalsIgnoreCase("activas")) {
            return null;
        }
        UsuarioLogueado quien = usuarioActual.obtener();
        if (quien == null || (quien.getRol() != Rol.ADMIN && quien.getRol() != Rol.SERVICIO)) {
            throw new com.donaciones.serviciodonacionesydonantes.excepciones.SinPermisoException(
                "Solo un administrador puede ver las entidades dadas de baja.");
        }
        if (estado.equalsIgnoreCase("bajas")) {
            return true;
        }
        if (estado.equalsIgnoreCase("todas")) {
            return false;
        }
        throw new com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException(
            "estado es activas, bajas o todas.");
    }

    public EntidadBeneficiariaController(
            GestorEntidadesBeneficiarias gestorEntidadesBeneficiarias,
            GestorNecesidades gestorNecesidades,
            GestorDonaciones gestorDonaciones,
            DonacionResponseMapper donacionResponseMapper,
            VerificadorPropiedad verificadorPropiedad,
            GestorRegistro gestorRegistro,
            GestorUsuarioActual usuarioActual) {
        this.usuarioActual = usuarioActual;
        this.gestorEntidadesBeneficiarias = gestorEntidadesBeneficiarias;
        this.gestorNecesidades = gestorNecesidades;
        this.gestorDonaciones = gestorDonaciones;
        this.donacionResponseMapper = donacionResponseMapper;
        this.verificadorPropiedad = verificadorPropiedad;
        this.gestorRegistro = gestorRegistro;
    }

    @Publico
    @GetMapping
    public PaginaResponse<EntidadResponse> obtenerTodas(
            @Parameter(description = "Busca en razón social, rubro y ciudad (coincidencia parcial).", example = "comedor")
                @RequestParam(required = false) String q,
            @Parameter(description = "activas (por defecto), bajas o todas. Las dadas de baja solo las ve el admin.") @RequestParam(required = false) String estado,
            @Parameter(description = "Ordenar por: nombre (por defecto), tipo o ciudad.") @RequestParam(required = false) String orden,
            @Parameter(description = "asc o desc.") @RequestParam(required = false) String direccion,
            @Parameter(description = "Número de página, empieza en 0.") @RequestParam(defaultValue = "0") int pagina,
            @Parameter(description = "Elementos por página (1 a 100).") @RequestParam(defaultValue = "20") int tamanio) {
        PaginaResponse.validar(pagina, tamanio);
        List<EntidadBeneficiaria> entidades = gestorEntidadesBeneficiarias.buscarPagina(q, bajas(estado), OrdenListado.de(orden, direccion), pagina, tamanio);
        // Las entregas y las necesidades de toda la página en una consulta cada una (antes, por entidad).
        List<UUID> ids = entidades.stream().map(EntidadBeneficiaria::getId).toList();
        var entregas = gestorDonaciones.entregasPorEntidad(ids);
        var vigentes = gestorNecesidades.contarVigentesPorEntidad(ids);
        List<EntidadResponse> contenido = entidades.stream()
            .map(entidad -> respuesta(entidad, vigentes.getOrDefault(entidad.getId(), 0L), entregas.getOrDefault(entidad.getId(),
                com.donaciones.serviciodonacionesydonantes.donaciones.repositories.EntregasDeEntidad.NINGUNA)))
            .toList();
        return PaginaResponse.de(contenido, pagina, tamanio, gestorEntidadesBeneficiarias.contar(q, bajas(estado)));
    }

    @Publico
    @GetMapping("/{id}")
    public ResponseEntity<EntidadResponse> obtenerPorId(
            @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id) {
        return ResponseEntity.ok(respuesta(gestorEntidadesBeneficiarias.obtenerPorId(id)));
    }

    /** Respuesta de una sola entidad (detalle, alta, edición). */
    private EntidadResponse respuesta(EntidadBeneficiaria entidad) {
        List<UUID> id = List.of(entidad.getId());
        return respuesta(entidad, gestorNecesidades.contarVigentesPorEntidad(id).getOrDefault(entidad.getId(), 0L),
            gestorDonaciones.entregasPorEntidad(id).getOrDefault(entidad.getId(),
                com.donaciones.serviciodonacionesydonantes.donaciones.repositories.EntregasDeEntidad.NINGUNA));
    }

    /** Arma la respuesta: necesidades activas sin cubrir, donaciones ya entregadas y fecha de la última entrega. */
    private EntidadResponse respuesta(EntidadBeneficiaria entidad, long necesidadesVigentes,
                                      com.donaciones.serviciodonacionesydonantes.donaciones.repositories.EntregasDeEntidad entregas) {
        return EntidadResponse.de(entidad, necesidadesVigentes, entregas.cantidad(), entregas.ultimaEntrega());
    }

    @Roles({Rol.ADMIN, Rol.ENTIDAD_BENEFICIARIA})
    @GetMapping("/{id}/donaciones-asignadas")
    public ResponseEntity<List<DonacionResponse>> obtenerDonacionesAsignadas(
            @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id,
            @Parameter(example = "EN_TRASLADO") @RequestParam(required = false) TipoEstadoDonacion estado) {
        verificadorPropiedad.exigirEntidad(id);
        gestorEntidadesBeneficiarias.obtenerPorId(id); // 404 si no existe
        FiltroDonaciones filtro = new FiltroDonaciones(null, id, estado, null, null, null, null, null, null, null);
        return ResponseEntity.ok(donacionResponseMapper.de(gestorDonaciones.listarDonacionesIndependientes(filtro)));
    }

    @Publico
    @GetMapping("/{id}/necesidades")
    public ResponseEntity<List<NecesidadResponse>> obtenerNecesidades(
            @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id,
            @RequestParam(required = false) Boolean activa,
            @RequestParam(required = false) Boolean satisfecha) {
        return ResponseEntity.ok(gestorNecesidades.listarNecesidadesDeEntidad(id, activa, satisfecha).stream()
            .map(NecesidadResponse::de)
            .toList());
    }

    @Roles({Rol.ADMIN, Rol.SERVICIO})
    @PostMapping
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Entidad beneficiaria", value = SwaggerExamples.ENTIDAD_BENEFICIARIA)
    ))
    public ResponseEntity<EntidadResponse> crear(@RequestBody EntidadBeneficiariaDto dto,
            @Parameter(description = "true: alta por una persona administradora; se le crea el usuario con una "
                + "contraseña temporal que le llega por mail. false (por defecto): la entidad queda sin usuario.")
            @RequestParam(defaultValue = "false") boolean conUsuario) {
        EntidadBeneficiaria creada = conUsuario
            ? gestorRegistro.registrarEntidad(dto, null)
            : gestorEntidadesBeneficiarias.crear(gestorEntidadesBeneficiarias.desde(dto));
        return ResponseEntity.status(201).body(respuesta(creada));
    }

    @Roles({Rol.ADMIN, Rol.ENTIDAD_BENEFICIARIA})
    @PutMapping("/{id}")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Entidad beneficiaria", value = SwaggerExamples.ENTIDAD_BENEFICIARIA_MODIFICACION)
    ))
    public ResponseEntity<EntidadResponse> modificar(
            @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id,
            @RequestBody EntidadBeneficiariaDto dto) {
        verificadorPropiedad.exigirEntidad(id);
        EntidadBeneficiaria entidad = gestorEntidadesBeneficiarias.obtenerPorId(id);
        // Se valida antes de tocar la entidad: si el CUIT ya es de otra, no queda nada modificado.
        gestorEntidadesBeneficiarias.validarDocumentoDisponible(dto.documento().detalle(), id);

        PersonaJuridica personaJuridica = entidad.getPersonaJuridica();
        // Primero los contactos: si cambia el correo y autenticación lo rechaza, no queda nada modificado.
        gestorEntidadesBeneficiarias.cambiarContactos(personaJuridica, dto.contactos());
        personaJuridica.setRazonSocial(dto.razonSocial());
        if (dto.tipoJuridico() != null) {
            personaJuridica.setTipo(dto.tipoJuridico());
        }
        personaJuridica.setRubro(dto.rubro());
        personaJuridica.getDocumento().setTipo(TipoDocumento.valueOf(dto.documento().tipo()));
        personaJuridica.getDocumento().setDetalle(dto.documento().detalle());
        copiarDireccion(personaJuridica.getDireccion(), dto.direccion());
        
        return ResponseEntity.ok(respuesta(gestorEntidadesBeneficiarias.guardar(entidad)));
    }

    /** Baja lógica: deja de listarse y sus necesidades no participan de la asignación. 409 si ya estaba dada de baja. */
    @Roles(Rol.ADMIN)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id) {
        gestorEntidadesBeneficiarias.darDeBaja(id);
        return ResponseEntity.noContent().build();
    }

    /** Deshace la baja: vuelve a listarse, sus necesidades participan de la asignación y puede iniciar sesión. */
    @Roles(Rol.ADMIN)
    @PatchMapping("/{id}/reactivar")
    public ResponseEntity<Void> reactivar(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id) {
        gestorEntidadesBeneficiarias.reactivar(id);
        return ResponseEntity.noContent().build();
    }

    private Direccion aDireccion(DireccionDto dto) {
        if (dto == null) {
            return new Direccion(null, 0, null, null, null, null, null);
        }

        return new Direccion(
            dto.calle(),
            dto.numero() == null ? 0 : dto.numero(),
            dto.ciudad(),
            dto.provincia(),
            dto.pais(),
            dto.departamento(),
            dto.codigoPostal()
        );
    }

    private void copiarDireccion(Direccion destino, DireccionDto dto) {
        Direccion origen = aDireccion(dto);
        destino.setCalle(origen.getCalle());
        destino.setNumero(origen.getNumero());
        destino.setCiudad(origen.getCiudad());
        destino.setProvincia(origen.getProvincia());
        destino.setPais(origen.getPais());
        destino.setDepartamento(origen.getDepartamento());
        destino.setCodigoPostal(origen.getCodigoPostal());
    }
}
