package com.donatrack.cliente.web.admin;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.donatrack.cliente.web.admin.AdminDatos.ParadaRuta;
import com.donatrack.cliente.web.admin.AdminDatos.RutaDetalle;

/**
 * Rutas de todos los camiones para un día (por defecto hoy): resumen del día, mapa con el recorrido de cada camión y
 * su ubicación, y el detalle de cada ruta con sus paradas en orden. Muestra qué chofer inició cada ruta y permite
 * pasársela a otro chofer habilitado (por ejemplo, si el que la inició no puede terminarla).
 */
@Controller
public class AdminRutasController {

    private final AdminApi api;

    public AdminRutasController(AdminApi api) {
        this.api = api;
    }

    @GetMapping("/admin/rutas")
    public String rutas(@RequestParam(required = false) String fecha,
                        @RequestParam(required = false) String q,
                        @RequestParam(defaultValue = "todas") String estado,
                        @RequestParam(defaultValue = "0") int pagina,
                        @RequestParam(required = false) Integer tamanio,
                        Model model, jakarta.servlet.http.HttpServletRequest pedido) {
        AdminVista.preparar(model, AdminVista.CAMIONES);
        LocalDate dia = LocalDate.now();
        if (fecha != null && !fecha.isBlank()) {
            try {
                dia = LocalDate.parse(fecha);
            } catch (DateTimeParseException e) {
                AdminVista.avisar(model, "warning", "Fecha inválida.", "Mostramos las rutas de hoy.");
            }
        }
        // Todas las rutas del día en una sola consulta (son pocas: una por camión). El resumen es del día completo; el
        // mapa muestra las que cumplen el filtro y las tarjetas se paginan acá.
        List<RutaDetalle> rutas = api.rutas(dia);
        String busqueda = q == null ? "" : q.trim().toUpperCase().replace(" ", "");
        String estadoValido = List.of("sin-iniciar", "en-curso", "terminada").contains(estado) ? estado : "todas";
        List<RutaDetalle> filtradas = rutas.stream()
                .filter(r -> busqueda.isEmpty() || (r.patente() != null && r.patente().toUpperCase().contains(busqueda)))
                .filter(r -> "todas".equals(estadoValido) || estadoValido.equals(claveEstado(r.estado())))
                .toList();
        int porPagina = com.donatrack.cliente.web.Paginacion.tamanioValido(tamanio);
        long paradas = rutas.stream().mapToLong(RutaDetalle::total).sum();
        long entregadas = rutas.stream().mapToLong(RutaDetalle::entregadas).sum();
        long noRecibidas = rutas.stream().mapToLong(RutaDetalle::noRecibidas).sum();

        model.addAttribute("fecha", dia.toString());
        model.addAttribute("esHoy", dia.equals(LocalDate.now()));
        model.addAttribute("hayRutas", !rutas.isEmpty());
        model.addAttribute("rutas", com.donatrack.cliente.web.Paginacion.recortar(filtradas, pagina, porPagina));
        model.addAttribute("paginacion", com.donatrack.cliente.web.Paginacion.deLista(filtradas, pagina, porPagina, pedido));
        model.addAttribute("q", q == null ? "" : q.trim());
        model.addAttribute("estado", estadoValido);
        model.addAttribute("estados", List.of(
                new com.donatrack.cliente.ui.Ui.Opcion("todas", "Todos los estados"),
                new com.donatrack.cliente.ui.Ui.Opcion("sin-iniciar", "Sin iniciar"),
                new com.donatrack.cliente.ui.Ui.Opcion("en-curso", "En curso"),
                new com.donatrack.cliente.ui.Ui.Opcion("terminada", "Terminada")));
        model.addAttribute("resumen", List.of(
                new Resumen("truck", "info", rutas.size(), "Camiones con ruta"),
                new Resumen("package", "neutral", paradas, "Entregas en total"),
                new Resumen("check-circle", "success", entregadas, "Entregadas"),
                new Resumen("clock", "orange", paradas - entregadas - noRecibidas, "Por entregar"),
                new Resumen("x", "danger", noRecibidas, "No recibidas")));
        // Las donaciones de las rutas de esta página, en una sola consulta: se ven al abrir cada parada.
        List<RutaDetalle> pagina_ = com.donatrack.cliente.web.Paginacion.recortar(filtradas, pagina, porPagina);
        model.addAttribute("donacionesPorId", api.donacionesPorIds(pagina_.stream()
                .flatMap(r -> r.paradas().stream()).flatMap(p -> p.idsDonaciones().stream()).toList()));
        model.addAttribute("datosMapa", filtradas.stream().map(AdminRutasController::paraMapa).toList());

        // Choferes: el nombre de quien inició cada ruta y, para reasignar, los habilitados de cada camión.
        Map<String, AdminDatos.Chofer> choferes = new LinkedHashMap<>();
        api.choferes().forEach(c -> choferes.put(c.id(), c));
        Map<String, List<AdminDatos.Chofer>> habilitados = new LinkedHashMap<>();
        if (!rutas.isEmpty()) {
            api.camiones().forEach(c -> habilitados.put(c.patente(),
                    c.choferes().stream().map(choferes::get).filter(java.util.Objects::nonNull).toList()));
        }
        // A quién se puede pasar cada ruta ya iniciada: los habilitados del camión, menos el que la inició.
        Map<String, List<AdminDatos.Chofer>> reasignables = new LinkedHashMap<>();
        for (RutaDetalle r : rutas) {
            reasignables.put(r.patente(), habilitados.getOrDefault(r.patente(), List.of()).stream()
                    .filter(c -> !c.id().equals(r.idChofer())).toList());
        }
        model.addAttribute("choferes", choferes);
        model.addAttribute("reasignables", reasignables);
        return "admin/rutas";
    }

    /** Pasa la ruta del día a otro chofer habilitado. */
    @PostMapping("/admin/rutas/reasignar")
    public String reasignar(@RequestParam String patente, @RequestParam String fecha, @RequestParam String idChofer,
                            RedirectAttributes redirect) {
        LocalDate dia = LocalDate.parse(fecha);
        api.reasignarChofer(patente, dia, idChofer);
        String nombre = api.choferes().stream().filter(c -> c.id().equals(idChofer)).map(AdminDatos.Chofer::nombre)
                .findFirst().orElse("el chofer elegido");
        AdminVista.avisar(redirect, "success", "La ruta del camión " + patente + " pasó a " + nombre + ".",
                "Desde ahora la sigue ese chofer.");
        return "redirect:/admin/rutas?fecha=" + fecha;
    }

    /** "Sin iniciar" → "sin-iniciar" (valor del filtro). */
    private static String claveEstado(String estado) {
        return estado == null ? "" : java.text.Normalizer.normalize(estado, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase().replace(' ', '-');
    }

    /** Lo que necesita el mapa (js/admin/rutas.js) de cada ruta. */
    /** Datos de una ruta para el mapa (js/admin/rutas.js); también los usa la hoja de ruta del chofer. */
    public static Map<String, Object> paraMapa(RutaDetalle ruta) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("patente", ruta.patente());
        datos.put("estado", ruta.estado());
        double[] camion = ruta.posicionCamion();
        datos.put("latitud", camion == null ? null : camion[0]);
        datos.put("longitud", camion == null ? null : camion[1]);
        datos.put("camionEnParada", ruta.camionEnUnaParada());
        datos.put("paradas", ruta.paradas().stream().filter(p -> p.latitud() != null && p.longitud() != null)
                .map(p -> paradaParaMapa(ruta, p)).toList());
        return datos;
    }

    private static Map<String, Object> paradaParaMapa(RutaDetalle ruta, ParadaRuta parada) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("orden", parada.orden());
        datos.put("entidad", parada.entidad());
        datos.put("direccion", parada.direccion());
        datos.put("estado", ruta.etiquetaPara(parada));
        datos.put("cerrada", parada.cerrada());
        datos.put("recorrida", ruta.recorrida(parada));
        datos.put("latitud", parada.latitud());
        datos.put("longitud", parada.longitud());
        return datos;
    }

    public record Resumen(String icono, String tono, long valor, String etiqueta) {
    }
}
