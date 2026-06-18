package controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import donaciones.GestorDonantes;
import dto.DonanteRequestDTO;
import enums.TipoContacto;
import personas.Contacto;
import personas.Donante;
import personas.Persona;
import personas.PersonaHumana;
import personas.PersonaJuridica;

@RestController
@RequestMapping("/api/donantes")
public class DonanteController {

    private final GestorDonantes gestorDonantes;

    public DonanteController(GestorDonantes gestorDonantes) {
        this.gestorDonantes = gestorDonantes;
    }

    @GetMapping
    public ResponseEntity<List<Donante>> obtenerTodos() {
        return ResponseEntity.ok(gestorDonantes.obtener());
    }

    @GetMapping("/{email}")
    public ResponseEntity<Donante> obtenerPorEmail(@PathVariable String email) {
        Donante donante = gestorDonantes.buscarPorEmail(email);
        if (donante == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(donante);
    }

    @PostMapping
    public ResponseEntity<Donante> crear(@RequestBody DonanteRequestDTO request) {
        Donante nuevoDonante = new Donante(aPersona(request), new ArrayList<>());
        gestorDonantes.crear(nuevoDonante);
        return ResponseEntity.status(201).body(nuevoDonante);
    }

    @PutMapping("/{email}")
    public ResponseEntity<Donante> actualizar(@PathVariable String email, @RequestBody DonanteRequestDTO request) {
        Donante donante = gestorDonantes.buscarPorEmail(email);
        if (donante == null) {
            return ResponseEntity.notFound().build();
        }
        actualizarDatosPersona(donante.getPersona(), request);
        gestorDonantes.modificar(donante);
        return ResponseEntity.ok(donante);
    }

    @DeleteMapping("/{email}")
    public ResponseEntity<Void> eliminar(@PathVariable String email) {
        Donante donante = gestorDonantes.buscarPorEmail(email);
        if (donante == null) {
            return ResponseEntity.notFound().build();
        }
        gestorDonantes.eliminar(donante);
        return ResponseEntity.noContent().build();
    }

    private Persona aPersona(DonanteRequestDTO request) {
        List<Contacto> contactos = request.contactos().stream()
                .map(c -> new Contacto(c.tipo(), c.detalle()))
                .toList();

        Contacto predeterminado = contactos.stream()
                .filter(c -> c.getDetalle().equals(request.contactoPredeterminadoDetalle()))
                .findFirst()
                .orElse(contactos.get(0));

        if ("HUMANA".equalsIgnoreCase(request.tipoPersona())) {
            return new PersonaHumana(contactos, predeterminado, request.tipoDocumento(), request.documento(),
                    request.nombre(), request.apellido(), request.fechaNacimiento(), request.genero(), null);
        }

        return new PersonaJuridica(contactos, predeterminado, request.tipoDocumento(), request.documento(),
                request.razonSocial(), new ArrayList<>(), request.tipoJuridico(), request.rubro());
    }

    private void actualizarDatosPersona(Persona persona, DonanteRequestDTO request) {
        persona.setTipoDocumento(request.tipoDocumento());
        persona.setDocumento(request.documento());
        if (persona instanceof PersonaHumana humana) {
            humana.setNombre(request.nombre());
            humana.setApellido(request.apellido());
        } else if (persona instanceof PersonaJuridica juridica) {
            juridica.setRazonSocial(request.razonSocial());
        }
    }
}