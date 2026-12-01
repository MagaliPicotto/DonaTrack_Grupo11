package com.donatrack.cliente.web.admin;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.donatrack.cliente.web.admin.AdminDatos.ParadaRuta;
import com.donatrack.cliente.web.admin.AdminDatos.RutaDetalle;

/**
 * Rutas de todos los camiones para un día (por defecto hoy): resumen del día, mapa con el recorrido de cada camión y
 * su ubicación, y el detalle de cada ruta con sus paradas en orden. Solo consulta: el admin no inicia rutas.
 */
@Controller
public class AdminRutasController {

    private final AdminApi api;

    public AdminRutasController(AdminApi api) {
        this.api = api;
    }

    @GetMapping("/admin/rutas")
    public String rutas(@RequestParam(required = false) String fecha, Model model) {
        AdminVista.preparar(model, AdminVista.CAMIONES);
        LocalDate dia = LocalDate.now();
        if (fecha != null && !fecha.isBlank()) {
            try {
                dia = LocalDate.parse(fecha);
            } catch (DateTimeParseException e) {
                AdminVista.avisar(model, "warning", "Fecha inválida.", "Mostramos las rutas de hoy.");
            }
        }
        List<RutaDetalle> rutas = api.rutas(dia);
        long paradas = rutas.stream().mapToLong(RutaDetalle::total).sum();
        long entregadas = rutas.stream().mapToLong(RutaDetalle::entregadas).sum();
        long noRecibidas = rutas.stream().mapToLong(RutaDetalle::noRecibidas).sum();

        model.addAttribute("fecha", dia.toString());
        model.addAttribute("esHoy", dia.equals(LocalDate.now()));
        model.addAttribute("rutas", rutas);
        model.addAttribute("resumen", List.of(
                new Resumen("truck", "info", rutas.size(), "Camiones con ruta"),
                new Resumen("package", "neutral", paradas, "Entregas en total"),
                new Resumen("check-circle", "success", entregadas, "Entregadas"),
                new Resumen("clock", "orange", paradas - entregadas - noRecibidas, "Por entregar"),
                new Resumen("x", "danger", noRecibidas, "No recibidas")));
        model.addAttribute("datosMapa", rutas.stream().map(AdminRutasController::paraMapa).toList());
        return "admin/rutas";
    }

    /** Lo que necesita el mapa (js/admin/rutas.js) de cada ruta. */
    private static Map<String, Object> paraMapa(RutaDetalle ruta) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("patente", ruta.patente());
        datos.put("estado", ruta.estado());
        datos.put("latitud", ruta.latitud());
        datos.put("longitud", ruta.longitud());
        datos.put("paradas", ruta.paradas().stream().filter(p -> p.latitud() != null && p.longitud() != null)
                .map(AdminRutasController::paradaParaMapa).toList());
        return datos;
    }

    private static Map<String, Object> paradaParaMapa(ParadaRuta parada) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("orden", parada.orden());
        datos.put("entidad", parada.entidad());
        datos.put("direccion", parada.direccion());
        datos.put("estado", parada.estadoEtiqueta());
        datos.put("cerrada", parada.cerrada());
        datos.put("latitud", parada.latitud());
        datos.put("longitud", parada.longitud());
        return datos;
    }

    public record Resumen(String icono, String tono, long valor, String etiqueta) {
    }
}
