package com.donaciones.serviciodonacionesydonantes.entidad.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.config.DeLaEntidad;
import com.donaciones.serviciodonacionesydonantes.config.SoloAdminOServicio;
import com.donaciones.serviciodonacionesydonantes.config.SwaggerExamples;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DireccionDto;
import com.donaciones.serviciodonacionesydonantes.entidad.dto.EntidadBeneficiariaDto;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.response.NecesidadResponse;
import com.donaciones.serviciodonacionesydonantes.necesidad.services.GestorNecesidades;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;
import com.donaciones.serviciodonacionesydonantes.persona.models.Documento;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.services.PersonaActualService;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoContacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;

@RestController
@RequestMapping("/entidades")
public class EntidadBeneficiariaController {
    private final GestorEntidadesBeneficiarias gestorEntidadesBeneficiarias;
    private final GestorAsignacion gestorAsignacion;
    private final GestorNecesidades gestorNecesidades;
    private final PersonaActualService personaActualService;

    public EntidadBeneficiariaController(
            GestorEntidadesBeneficiarias gestorEntidadesBeneficiarias,
            GestorAsignacion gestorAsignacion,
            GestorNecesidades gestorNecesidades,
            PersonaActualService personaActualService) {
        this.gestorEntidadesBeneficiarias = gestorEntidadesBeneficiarias;
        this.gestorAsignacion = gestorAsignacion;
        this.gestorNecesidades = gestorNecesidades;
        this.personaActualService = personaActualService;
    }

    @SoloAdminOServicio
    @GetMapping
    public ResponseEntity<List<EntidadBeneficiaria>> obtenerTodas() {
        return ResponseEntity.ok(gestorEntidadesBeneficiarias.getEntidadesBeneficiarias());
    }

    @SoloAdminOServicio
    @GetMapping("/{id}")
    public ResponseEntity<EntidadBeneficiaria> obtenerPorId(
            @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id) {
        return ResponseEntity.ok(gestorEntidadesBeneficiarias.obtenerPorId(id));
    }

    @DeLaEntidad
    @GetMapping("/{id}/donaciones-asignadas")
    public ResponseEntity<List<DonacionIndependiente>> obtenerDonacionesAsignadas(
            @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id) {
        return ResponseEntity.ok(gestorEntidadesBeneficiarias.obtenerDonacionesAsignadas(
            id,
            gestorAsignacion.listarRealizadas()
        ));
    }

    @SoloAdminOServicio
    @GetMapping("/{id}/necesidades")
    public ResponseEntity<List<NecesidadResponse>> obtenerNecesidades(
            @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id,
            @RequestParam(required = false) Boolean activa,
            @RequestParam(required = false) Boolean satisfecha) {
        return ResponseEntity.ok(gestorNecesidades.listarNecesidadesDeEntidad(id, activa, satisfecha).stream()
            .map(NecesidadResponse::de)
            .toList());
    }

    @PostMapping
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Entidad beneficiaria", value = SwaggerExamples.ENTIDAD_BENEFICIARIA)
    ))
    public ResponseEntity<EntidadBeneficiaria> crear(@RequestBody EntidadBeneficiariaDto dto) {
        List<Contacto> contactos = dto.contactos().stream()
            .map(c -> new Contacto(TipoContacto.valueOf(c.tipo()), c.detalle(), c.esPredeterminado()))
            .toList();

        Direccion direccion = aDireccion(dto.direccion());

        Documento documento = new Documento(TipoDocumento.valueOf(dto.documento().tipo()), dto.documento().detalle());

        PersonaJuridica personaJuridica = new PersonaJuridica(contactos, direccion, documento,
            dto.razonSocial(), new ArrayList<>(), dto.tipoJuridico(), dto.rubro());
        // Un usuario se vincula a sí mismo. Un admin o un servicio dan de alta entidades de otra persona.
        personaActualService.idUsuarioAVincular().ifPresent(idUsuario -> {
            personaActualService.exigirSinPersona(idUsuario);
            personaJuridica.vincularUsuario(idUsuario);
        });

        EntidadBeneficiaria entidad = new EntidadBeneficiaria(personaJuridica, null);

        return ResponseEntity.status(201).body(gestorEntidadesBeneficiarias.crear(entidad));
    }

    @DeLaEntidad
    @PutMapping("/{id}")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Entidad beneficiaria", value = SwaggerExamples.ENTIDAD_BENEFICIARIA_MODIFICACION)
    ))
    public ResponseEntity<EntidadBeneficiaria> modificar(
            @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id,
            @RequestBody EntidadBeneficiariaDto dto) {
        EntidadBeneficiaria entidad = gestorEntidadesBeneficiarias.obtenerPorId(id);
        // Se valida antes de tocar la entidad: si el CUIT ya es de otra, no queda nada modificado.
        gestorEntidadesBeneficiarias.validarDocumentoDisponible(dto.documento().detalle(), id);

        PersonaJuridica personaJuridica = entidad.getPersonaJuridica();
        personaJuridica.setRazonSocial(dto.razonSocial());
        //personaJuridica.setTipo(TipoJuridico.valueOf(dto.tipoJuridico()));
        personaJuridica.setRubro(dto.rubro());
        personaJuridica.getDocumento().setTipo(TipoDocumento.valueOf(dto.documento().tipo()));
        personaJuridica.getDocumento().setDetalle(dto.documento().detalle());
        copiarDireccion(personaJuridica.getDireccion(), dto.direccion());
        
        return ResponseEntity.ok(gestorEntidadesBeneficiarias.guardar(entidad));
    }

    @DeLaEntidad
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable("id") UUID id) {
        gestorEntidadesBeneficiarias.eliminar(id);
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
