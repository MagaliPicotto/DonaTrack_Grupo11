package com.donatrack.cliente.web;

import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.donatrack.cliente.ui.Ui.Opcion;
import com.donatrack.cliente.web.admin.AdminDonantesController;
import com.donatrack.cliente.web.admin.AdminEntidadesController;
import com.donatrack.cliente.web.autenticacion.AutenticacionController;
import com.donatrack.cliente.web.autenticacion.IngresoGoogleController;

/** Provincias y ciudades para los selects de dirección de los formularios que los usan. */
@ControllerAdvice(assignableTypes = {AdminDonantesController.class, AdminEntidadesController.class, AutenticacionController.class,
        IngresoGoogleController.class})
class UbicacionesAvisos {

    private final ObjectProvider<CatalogoUbicaciones> catalogo;

    UbicacionesAvisos(ObjectProvider<CatalogoUbicaciones> catalogo) {
        this.catalogo = catalogo;
    }

    @ModelAttribute("opcionesProvincia")
    List<Opcion> opcionesProvincia() {
        CatalogoUbicaciones c = catalogo.getIfAvailable();
        return c == null ? List.of() : c.porProvincia().keySet().stream().map(p -> new Opcion(p, p)).toList();
    }

    @ModelAttribute("ubicacionesJson")
    String ubicacionesJson() {
        CatalogoUbicaciones c = catalogo.getIfAvailable();
        return c == null ? "{}" : c.json();
    }
}
