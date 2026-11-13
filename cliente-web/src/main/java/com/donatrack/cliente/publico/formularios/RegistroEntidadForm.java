package com.donatrack.cliente.publico.formularios;

/** Registro de entidad beneficiaria (POST /entidades). Por defecto, tipo jurídico ONG. */
public class RegistroEntidadForm extends RegistroConRepresentantesForm {

    public RegistroEntidadForm() {
        setTipoJuridico("ONG");
    }

}
