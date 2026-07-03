package com.donaciones.serviciodonacionesydonantes.donante.controllers;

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

import com.donaciones.serviciodonacionesydonantes.donante.dto.CambiarContacto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.ContactoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaHumanaResponseDTO;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.donante.services.GestorDonantes;
import com.donaciones.serviciodonacionesydonantes.donante.services.ImportacionDonantesService;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoContacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;

@RestController
@RequestMapping("/donantes")
public class DonanteController {

    private final GestorDonantes gestorDonantes;
    private final ImportacionDonantesService importacionDonantesService;

    public DonanteController(GestorDonantes gestorDonantes,
            ImportacionDonantesService importacionDonantesService) {
        this.gestorDonantes = gestorDonantes;
        this.importacionDonantesService = importacionDonantesService;
    }

    @PostMapping
    public ResponseEntity<Void> crear(@RequestBody CrearDonanteDTO request) {
        gestorDonantes.crear(request);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> modificar(@PathVariable int id,
            @RequestBody CrearDonanteDTO request) {
        gestorDonantes.modificar(id, request);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        gestorDonantes.eliminar(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping
    public ResponseEntity<List<Donante>> listar() {
        return ResponseEntity.ok(gestorDonantes.listar());
    }

    @GetMapping("/personas-humanas")
    public ResponseEntity<PersonaHumanaResponseDTO> buscarPersonaHumanaPorDocumento(
            @RequestParam TipoDocumento tipoDocumento,
            @RequestParam String documento) {
        return ResponseEntity.ok(gestorDonantes.buscarPersonaHumanaPorDocumento(tipoDocumento, documento));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Donante> buscarPorId(@PathVariable int id) {
        return ResponseEntity.ok(gestorDonantes.buscarPorId(id));
    }

    @GetMapping("/{id}/contacto-predeterminado")
    public ResponseEntity<ContactoDto> obtenerContactoPredeterminado(@PathVariable int id) {
        Contacto contacto = gestorDonantes.obtenerContactoPredeterminado(id);
        return ResponseEntity.ok(new ContactoDto(
            contacto.getTipo().name(),
            contacto.getDetalle(),
            contacto.esPredeterminado()
        ));
    }

    @PostMapping("/{id}/contactos")
    public ResponseEntity<Void> agregarContacto(@PathVariable int id,
            @RequestBody Contacto contacto) {
        gestorDonantes.agregarContacto(id, contacto);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}/contactos/{tipoContacto}")
    public ResponseEntity<Void> eliminarContacto(@PathVariable int id,
            @PathVariable TipoContacto tipoContacto) {
        gestorDonantes.eliminarContacto(id, tipoContacto);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{id}/contacto-predeterminado")
    public ResponseEntity<Void> cambiarContactoPredeterminado(
            @PathVariable int id,
            @RequestBody CambiarContacto request) {
        try {
            gestorDonantes.cambiarContactoPredeterminado(id, request.tipo());
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PatchMapping("/{id}/direccion")
    public ResponseEntity<Void> actualizarDireccion(@PathVariable int id,
            @RequestBody Direccion direccion) {
        gestorDonantes.actualizarDireccion(id, direccion);
        return ResponseEntity.ok().build();
    }

    @PostMapping(value = "/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> importarCSV(@RequestParam("archivo") MultipartFile archivo) throws IOException {
        importacionDonantesService.importar(archivo);
        return ResponseEntity.ok().build();
    }
}
