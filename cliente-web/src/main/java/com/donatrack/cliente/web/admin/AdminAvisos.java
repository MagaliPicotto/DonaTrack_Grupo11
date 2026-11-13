package com.donatrack.cliente.web.admin;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.donatrack.cliente.conexiones.errores.ConexionException;

/** Cantidad de entregas fallidas para la campana de la barra del admin; si el servicio no responde, no se muestra. */
@ControllerAdvice(assignableTypes = {AdminPanelController.class, AdminDonacionesController.class, AdminDonantesController.class,
        AdminEntidadesController.class, AdminCamionesController.class, AdminCategoriasController.class,
        AdminAsignacionController.class, AdminRankingController.class, AdminRutasController.class})
class AdminAvisos {

    private final ObjectProvider<AdminApi> api;

    AdminAvisos(ObjectProvider<AdminApi> api) {
        this.api = api;
    }

    @ModelAttribute("adminNotificaciones")
    int adminNotificaciones() {
        try {
            AdminApi admin = api.getIfAvailable();
            return admin == null ? 0 : admin.cantidadEntregasFallidas();
        } catch (ConexionException e) {
            return 0;
        }
    }
}
