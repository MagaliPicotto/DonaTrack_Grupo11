package com.donaciones.serviciodonacionesydonantes.registro.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Roles;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.UsuarioLogueado;
import com.donaciones.serviciodonacionesydonantes.autorizacion.services.GestorUsuarioActual;
import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;
import com.donaciones.serviciodonacionesydonantes.entidad.dto.EntidadBeneficiariaDto;
import com.donaciones.serviciodonacionesydonantes.registro.dto.RegistroResponse;
import com.donaciones.serviciodonacionesydonantes.registro.services.GestorRegistro;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

/**
 * Completar el registro de quien entró con Google por primera vez: ya tiene usuario, pero sin rol ni persona. Elige si
 * es donante o entidad beneficiaria y carga sus datos (sin contraseña). Solo lo puede usar un usuario sin rol.
 * Va aparte de RegistroController porque aquel es público entero.
 */
@RestController
@RequestMapping("/registro/completar")
@Roles(Rol.REGISTRO_PENDIENTE)
public class CompletarRegistroController {

    private final GestorRegistro gestorRegistro;
    private final GestorUsuarioActual usuarioActual;

    public CompletarRegistroController(GestorRegistro gestorRegistro, GestorUsuarioActual usuarioActual) {
        this.gestorRegistro = gestorRegistro;
        this.usuarioActual = usuarioActual;
    }

    @Operation(summary = "Completar el registro como persona donante",
        description = "Mismos datos que POST /donantes. El contacto MAIL tiene que ser el email de la cuenta de Google. "
            + "Crea el donante y le da el rol DONANTE al usuario: después hay que renovar el token (/refresh) para que "
            + "lo tenga. 400 si faltan datos o el MAIL no coincide; 409 si el email o el documento ya están registrados.")
    @PostMapping("/donante")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistroResponse completarDonante(@Valid @RequestBody CrearDonanteDTO datos) {
        UsuarioLogueado usuario = usuarioActual.obtener();
        return new RegistroResponse(gestorRegistro.completarDonante(usuario.getIdUsuario(), usuario.getEmail(), datos));
    }

    @Operation(summary = "Completar el registro como entidad beneficiaria",
        description = "Mismos datos que POST /entidades. El contacto MAIL tiene que ser el email de la cuenta de Google. "
            + "Crea la entidad y le da el rol ENTIDAD_BENEFICIARIA al usuario: después hay que renovar el token. "
            + "400 si faltan datos o el MAIL no coincide; 409 si el email o el CUIT ya están registrados.")
    @PostMapping("/entidad")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistroResponse completarEntidad(@Valid @RequestBody EntidadBeneficiariaDto datos) {
        UsuarioLogueado usuario = usuarioActual.obtener();
        return new RegistroResponse(gestorRegistro.completarEntidad(usuario.getIdUsuario(), usuario.getEmail(), datos));
    }
}
