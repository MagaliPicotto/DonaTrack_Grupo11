package com.broker.broker.entrega.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.broker.broker.autorizacion.anotaciones.Roles;
import com.broker.broker.autorizacion.models.Rol;
import com.broker.broker.autorizacion.service.VerificadorPropiedad;
import com.broker.broker.entrega.dto.EntregaRecibida;
import com.broker.broker.entrega.dto.FotosEntrega;
import com.broker.broker.entrega.service.EnrutadorEntrega;

@RestController
@RequestMapping("/entregas")
public class EntregaController {
    private final EnrutadorEntrega enrutadorEntrega;
    private final VerificadorPropiedad verificadorPropiedad;

    public EntregaController(EnrutadorEntrega enrutadorEntrega, VerificadorPropiedad verificadorPropiedad) {
        this.enrutadorEntrega = enrutadorEntrega;
        this.verificadorPropiedad = verificadorPropiedad;
    }

    @Roles(Rol.SERVICIO)
    @PostMapping("/{idEntrega}/recibida")
    public ResponseEntity<String> confirmarRecepcion(
            @PathVariable String idEntrega,
            @RequestBody(required = false) EntregaRecibida entregaRecibida) {
        String foto = entregaRecibida == null ? null : entregaRecibida.getFoto();
        return enrutadorEntrega.confirmarRecepcion(idEntrega, foto);
    }

    @Roles({ Rol.ADMIN, Rol.SERVICIO })
    @PostMapping("/{idEntrega}/fotos")
    public ResponseEntity<String> cargarFotos(
            @PathVariable String idEntrega,
            @RequestBody(required = false) FotosEntrega fotosEntrega) {
        return enrutadorEntrega.cargarFotos(idEntrega, fotosEntrega == null ? null : fotosEntrega.fotos());
    }

    @Roles({ Rol.ADMIN, Rol.SERVICIO })
    @GetMapping
    public ResponseEntity<String> listarEntregas(@RequestParam(required = false) String estado) {
        return enrutadorEntrega.listarEntregas(estado);
    }

    @Roles({ Rol.ADMIN, Rol.SERVICIO, Rol.DONANTE, Rol.ENTIDAD_BENEFICIARIA })
    @GetMapping("/seguimiento")
    public ResponseEntity<String> obtenerSeguimientos(@RequestParam String idsDonacion) {
        verificadorPropiedad.exigirParticipaDeTodas(idsDonacion);
        return enrutadorEntrega.obtenerSeguimientos(idsDonacion);
    }

    @Roles({ Rol.ADMIN, Rol.SERVICIO, Rol.DONANTE, Rol.ENTIDAD_BENEFICIARIA })
    @GetMapping("/donaciones/{idDonacion}/seguimiento")
    public ResponseEntity<String> obtenerSeguimientoDonacion(@PathVariable String idDonacion) {
        verificadorPropiedad.exigirParticipaDeTodas(idDonacion);
        return enrutadorEntrega.obtenerSeguimientoDonacion(idDonacion);
    }

    @Roles(Rol.SERVICIO)
    @PostMapping("/{idEntrega}/no-recibida")
    public ResponseEntity<String> marcarNoRecibida(@PathVariable String idEntrega) {
        return enrutadorEntrega.marcarNoRecibida(idEntrega);
    }

    /** Revisión del administrador: la entrega no recibida vuelve a pendiente y entra en la próxima ruta. */
    @Roles({ Rol.ADMIN, Rol.SERVICIO })
    @PostMapping("/{idEntrega}/pendiente")
    public ResponseEntity<String> marcarPendiente(@PathVariable String idEntrega) {
        return enrutadorEntrega.marcarPendiente(idEntrega);
    }
}
