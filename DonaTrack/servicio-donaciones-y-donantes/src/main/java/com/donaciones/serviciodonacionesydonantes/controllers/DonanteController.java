package com.donaciones.serviciodonacionesydonantes.controllers;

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

import com.donaciones.serviciodonacionesydonantes.dto.donanteDto.ContactoDto;
import com.donaciones.serviciodonacionesydonantes.dto.donanteDto.DonanteHumanoRequestDTO;
import com.donaciones.serviciodonacionesydonantes.dto.donanteDto.DonanteJuridicoRequestDTO;
import com.donaciones.serviciodonacionesydonantes.dto.donanteDto.DonanteResponseDTO;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.Contacto;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.Direccion;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.Donante;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.Persona;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.services.DonanteService;

@RestController
@RequestMapping("/api/donantes")
public class DonanteController {

    private final DonanteService gestorDonantes;

    // Spring inyecta GestorDonantes automáticamente (necesita @Service en esa clase)
    public DonanteController(DonanteService gestorDonantes) {
        this.gestorDonantes = gestorDonantes;
    }

    // GET /api/donantes → lista todos
    @GetMapping
    public ResponseEntity<List<DonanteResponseDTO>> obtenerTodos() {
        List<DonanteResponseDTO> respuesta = gestorDonantes.obtener().stream()
                .map(this::toResponseDTO)
                .toList();
        return ResponseEntity.ok(respuesta);
    }

    // GET /api/donantes/{documento} → busca uno por documento
    @GetMapping("/{documento}")
    public ResponseEntity<DonanteResponseDTO> obtenerPorDocumento(@PathVariable String documento) {
        Donante donante = gestorDonantes.getDonanteById(documento);
        if (donante == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(toResponseDTO(donante));
    }

    // POST /api/donantes/humano → crea donante humano
    @PostMapping("/humano")
    public ResponseEntity<DonanteResponseDTO> crearHumano(@RequestBody DonanteHumanoRequestDTO request) {
        List<Contacto> contactos = request.contactos().stream()
                .map(c -> new Contacto(c.tipo(), c.detalle()))
                .toList();

        Contacto predeterminado = contactos.stream()
                .filter(c -> c.getDetalle().equals(request.emailContactoPredeterminado()))
                .findFirst()
                .orElse(contactos.get(0));

        Direccion direccion = new Direccion(
                request.direccion().calle(), request.direccion().numero(),
                request.direccion().ciudad(), request.direccion().provincia(),
                request.direccion().pais(), request.direccion().departamento(),
                request.direccion().codigoPostal());

        PersonaHumana persona = new PersonaHumana(contactos, predeterminado,
                request.tipoDocumento(), request.documento(),
                request.nombre(), request.apellido(),
                request.fechaNacimiento(), request.genero(), direccion);

        Donante nuevo = new Donante(persona, null);
        gestorDonantes.crear(nuevo);

        return ResponseEntity.status(201).body(toResponseDTO(nuevo));
    }

    // POST /api/donantes/juridico → crea donante jurídico
    @PostMapping("/juridico")
    public ResponseEntity<DonanteResponseDTO> crearJuridico(@RequestBody DonanteJuridicoRequestDTO request) {
        List<Contacto> contactos = request.contactos().stream()
                .map(c -> new Contacto(c.tipo(), c.detalle()))
                .toList();

        Contacto predeterminado = contactos.stream()
                .filter(c -> c.getDetalle().equals(request.emailContactoPredeterminado()))
                .findFirst()
                .orElse(contactos.get(0));

        PersonaJuridica persona = new PersonaJuridica(contactos, predeterminado,
                request.tipoDocumento(), request.documento(),
                request.razonSocial(), null, request.tipo(), request.rubro());

        Donante nuevo = new Donante(persona, null);
        gestorDonantes.crear(nuevo);

        return ResponseEntity.status(201).body(toResponseDTO(nuevo));
    }

    // PUT /api/donantes/{documento} → modifica
    @PutMapping("/{documento}")
    public ResponseEntity<DonanteResponseDTO> actualizar(
            @PathVariable String documento,
            @RequestBody DonanteHumanoRequestDTO request) {

        Donante donante = gestorDonantes.getDonanteById(documento);
        if (donante == null) {
            return ResponseEntity.notFound().build();
        }

        Persona persona = donante.getPersona();
        persona.setDocumento(request.documento());
        persona.setTipoDocumento(request.tipoDocumento());

        if (persona instanceof PersonaHumana humana) {
            humana.setNombre(request.nombre());
            humana.setApellido(request.apellido());
            humana.setGenero(request.genero());
            humana.setFechaNacimiento(request.fechaNacimiento());
        }

        gestorDonantes.modificar(donante);
        return ResponseEntity.ok(toResponseDTO(donante));
    }

    // DELETE /api/donantes/{documento} → elimina
    @DeleteMapping("/{documento}")
    public ResponseEntity<Void> eliminar(@PathVariable String documento) {
        Donante donante = gestorDonantes.getDonanteById(documento);
        if (donante == null) {
            return ResponseEntity.notFound().build();
        }
        gestorDonantes.eliminar(donante);
        return ResponseEntity.noContent().build();
    }

    // Convierte Donante → DonanteResponseDTO
    private DonanteResponseDTO toResponseDTO(Donante donante) {
        Persona persona = donante.getPersona();

        String tipo = persona instanceof PersonaHumana ? "HUMANA" : "JURIDICA";
        String nombre = persona instanceof PersonaHumana h
                ? h.getNombre() + " " + h.getApellido()
                : ((PersonaJuridica) persona).getRazonSocial();

        List<ContactoDto> contactos = persona.getContactos().stream()
                .map(c -> new ContactoDto(c.getTipo(), c.getDetalle()))
                .toList();

        return new DonanteResponseDTO(
                tipo,
                persona.getTipoDocumento().name(),
                persona.getDocumento(),
                nombre,
                contactos,
                donante.getDonaciones().size());
    }
}