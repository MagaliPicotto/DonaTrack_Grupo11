package com.donatrack.cliente.web.autenticacion;

import java.util.HashMap;
import java.util.Map;

/** Formulario de registro de una entidad beneficiaria. Arma los datos con el formato de POST /entidades. */
public record RegistroEntidadForm(
    String razonSocial,
    String tipoJuridico,
    String rubro,
    String cuit,
    String email,
    String telefono,
    String calle,
    Integer numero,
    String ciudad,
    String provincia,
    String codigoPostal,
    String contrasena,
    String confirmacion
) {

    /** El mismo formulario con el email de la cuenta (al completar el registro no se puede cambiar). */
    public RegistroEntidadForm conEmail(String emailCuenta) {
        return new RegistroEntidadForm(razonSocial, tipoJuridico, rubro, cuit, emailCuenta, telefono, calle, numero,
            ciudad, provincia, codigoPostal, null, null);
    }

    public Map<String, Object> datos() {
        Map<String, Object> datos = new HashMap<>();
        datos.put("razonSocial", razonSocial);
        datos.put("tipoJuridico", tipoJuridico);
        datos.put("rubro", rubro);
        datos.put("contactos", RegistroDonanteForm.Contactos.de(email, telefono));
        datos.put("direccion", RegistroDonanteForm.Contactos.direccion(calle, numero, ciudad, provincia, codigoPostal));
        datos.put("documento", Map.of("tipo", "CUIT", "detalle", cuit == null ? "" : cuit.trim()));
        return datos;
    }
}
