package com.donaciones.serviciodonacionesydonantes.entidad.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.config.SwaggerExamples;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DireccionDto;
import com.donaciones.serviciodonacionesydonantes.entidad.dto.EntidadBeneficiariaDto;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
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
    private final GestorAsignacion gestorAsignacion;

    public EntidadBeneficiariaController(
            GestorEntidadesBeneficiarias gestorEntidadesBeneficiarias,
            GestorAsignacion gestorAsignacion) {
        this.gestorEntidadesBeneficiarias = gestorEntidadesBeneficiarias;
        this.gestorAsignacion = gestorAsignacion;
    }

    @GetMapping
    public ResponseEntity<List<EntidadBeneficiaria>> obtenerTodas() {
        return ResponseEntity.ok(gestorEntidadesBeneficiarias.getEntidadesBeneficiarias());
    }

    @GetMapping("/{cuit}")
    public ResponseEntity<EntidadBeneficiaria> obtenerPorDocumento(
            @Parameter(example = "30555555555") @PathVariable("cuit") String cuit) {
        EntidadBeneficiaria entidad = gestorEntidadesBeneficiarias.obtenerPorDocumento(cuit);
        if (entidad == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(entidad);
    }

    @GetMapping("/{cuit}/donaciones-asignadas")
    public ResponseEntity<List<DonacionIndependiente>> obtenerDonacionesAsignadas(
            @Parameter(example = "30555555555") @PathVariable("cuit") String cuit) {
        List<DonacionIndependiente> donaciones = gestorEntidadesBeneficiarias.obtenerDonacionesAsignadas(
            cuit,
            gestorAsignacion.getAsignacionesRealizadas()
        );

        if (donaciones == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(donaciones);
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


        EntidadBeneficiaria entidad = new EntidadBeneficiaria(personaJuridica, null);
        
        if (gestorEntidadesBeneficiarias.crear(entidad) == null) {
            return ResponseEntity.status(409).build();
        }
        return ResponseEntity.status(201).body(entidad);
    }

    @PutMapping("/{cuit}")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Entidad beneficiaria", value = SwaggerExamples.ENTIDAD_BENEFICIARIA)
    ))
    public ResponseEntity<EntidadBeneficiaria> modificar(
            @Parameter(example = "30555555555") @PathVariable("cuit") String cuit,
            @RequestBody EntidadBeneficiariaDto dto) {
        EntidadBeneficiaria entidad = gestorEntidadesBeneficiarias.obtenerPorDocumento(cuit);
        if (entidad == null) return ResponseEntity.notFound().build();

        PersonaJuridica personaJuridica = entidad.getPersonaJuridica();
        personaJuridica.setRazonSocial(dto.razonSocial());
        //personaJuridica.setTipo(TipoJuridico.valueOf(dto.tipoJuridico()));
        personaJuridica.setRubro(dto.rubro());
        personaJuridica.getDocumento().setTipo(TipoDocumento.valueOf(dto.documento().tipo()));
        personaJuridica.getDocumento().setDetalle(dto.documento().detalle());
        copiarDireccion(personaJuridica.getDireccion(), dto.direccion());
        EntidadBeneficiaria modificada = gestorEntidadesBeneficiarias.modificar(entidad);
        if (modificada == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(modificada);
    }

    @DeleteMapping("/{documento}")
    public ResponseEntity<Void> eliminar(
            @Parameter(example = "30555555555") @PathVariable("documento") String documento) {
        boolean eliminado = gestorEntidadesBeneficiarias.eliminar(documento);
        if (!eliminado) return ResponseEntity.notFound().build();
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
