package com.broker.broker.entrega.controllers;

import org.springframework.security.access.prepost.PreAuthorize;
import com.broker.broker.seguridad.Permisos;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.broker.broker.entrega.dto.EntregaRecibida;
import com.broker.broker.entrega.dto.FotosEntrega;
import com.broker.broker.entrega.service.EnrutadorEntrega;

@RestController
@RequestMapping("/entregas")
public class EntregaController {
    private final EnrutadorEntrega enrutadorEntrega;

    public EntregaController(EnrutadorEntrega enrutadorEntrega) {
        this.enrutadorEntrega = enrutadorEntrega;
    }

    @PreAuthorize(Permisos.SERVICIO)
    @PostMapping("/{idEntrega}/recibida")
    public ResponseEntity<String> confirmarRecepcion(
            @PathVariable String idEntrega,
            @RequestBody(required = false) EntregaRecibida entregaRecibida) {
        String foto = entregaRecibida == null ? null : entregaRecibida.getFoto();
        return enrutadorEntrega.confirmarRecepcion(idEntrega, foto);
    }

    @PreAuthorize(Permisos.ADMIN_O_SERVICIO)
    @PostMapping("/{idEntrega}/fotos")
    public ResponseEntity<String> cargarFotos(
            @PathVariable String idEntrega,
            @RequestBody(required = false) FotosEntrega fotosEntrega) {
        return enrutadorEntrega.cargarFotos(idEntrega, fotosEntrega == null ? null : fotosEntrega.fotos());
    }

    @PreAuthorize(Permisos.ADMIN_O_SERVICIO)
    @GetMapping
    public ResponseEntity<String> listarEntregas(@RequestParam(required = false) String estado) {
        return enrutadorEntrega.listarEntregas(estado);
    }

    @PreAuthorize(Permisos.ADMIN_O_SERVICIO + " or (hasAnyRole('DONANTE','ENTIDAD_BENEFICIARIA') and @autorizacion.participaDeTodas(#idsDonacion))")
    @GetMapping("/seguimiento")
    public ResponseEntity<String> obtenerSeguimientos(@RequestParam String idsDonacion) {
        return enrutadorEntrega.obtenerSeguimientos(idsDonacion);
    }

    @PreAuthorize(Permisos.ADMIN_O_SERVICIO + " or (hasAnyRole('DONANTE','ENTIDAD_BENEFICIARIA') and @autorizacion.participaDeTodas(#idDonacion))")
    @GetMapping("/donaciones/{idDonacion}/seguimiento")
    public ResponseEntity<String> obtenerSeguimientoDonacion(@PathVariable String idDonacion) {
        return enrutadorEntrega.obtenerSeguimientoDonacion(idDonacion);
    }

    @PreAuthorize(Permisos.SERVICIO)
    @PostMapping("/{idEntrega}/no-recibida")
    public ResponseEntity<String> marcarNoRecibida(@PathVariable String idEntrega) {
        return enrutadorEntrega.marcarNoRecibida(idEntrega);
    }

    /** Revisión del administrador: la entrega no recibida vuelve a pendiente y entra en la próxima ruta. */
    @PreAuthorize(Permisos.ADMIN_O_SERVICIO)
    @PostMapping("/{idEntrega}/pendiente")
    public ResponseEntity<String> marcarPendiente(@PathVariable String idEntrega) {
        return enrutadorEntrega.marcarPendiente(idEntrega);
    }
}
