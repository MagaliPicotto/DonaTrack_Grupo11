package com.donatrack.cliente.web.admin;

import static com.donatrack.cliente.web.admin.AdminDonacionesController.noEncontrado;
import static com.donatrack.cliente.web.admin.AdminDonacionesController.tieneValor;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.donatrack.cliente.ui.Ui.Opcion;
import com.donatrack.cliente.web.admin.AdminDatos.Camion;

/**
 * Camiones: alta, baja, modificación y disponibilidad (bocetos 51 y 52, R18).
 * El modelo de logística tiene patente, volumen, altura, peso y disponible / no disponible.
 */
@Controller
public class AdminCamionesController {

    private final AdminApi api;

    public AdminCamionesController(AdminApi api) {
        this.api = api;
    }

    @GetMapping("/admin/camiones")
    public String listado(@RequestParam(defaultValue = "0") int pagina, @RequestParam(required = false) Integer tamanio,
                          @RequestParam(required = false) String orden, @RequestParam(required = false) String direccion,
                          @RequestParam(defaultValue = "disponibles") String vista,
                          @RequestParam(required = false) String q,
                          Model model, jakarta.servlet.http.HttpServletRequest pedido) {
        AdminVista.preparar(model, AdminVista.CAMIONES);
        // El broker devuelve la flota completa (no pagina ni ordena): se ordena y recorta acá.
        com.donatrack.cliente.web.Ordenamiento ordenamiento = com.donatrack.cliente.web.Ordenamiento.de(orden, direccion,
                java.util.Set.of("patente", "volumen", "altura", "peso", "disponible"), pedido);
        java.util.Comparator<Camion> comparador = switch (ordenamiento.campo() == null ? "patente" : ordenamiento.campo()) {
            case "volumen" -> java.util.Comparator.comparingDouble(Camion::volumen);
            case "altura" -> java.util.Comparator.comparingDouble(Camion::altura);
            case "peso" -> java.util.Comparator.comparingDouble(Camion::peso);
            case "disponible" -> java.util.Comparator.comparing(Camion::disponible);
            default -> java.util.Comparator.comparing(Camion::patente, String.CASE_INSENSITIVE_ORDER);
        };
        if ("desc".equals(ordenamiento.direccion())) {
            comparador = comparador.reversed();
        }
        List<Camion> flota = api.camiones();
        boolean disponibles = !"no-disponibles".equals(vista);
        // Búsqueda por patente: sin espacios ni guiones y sin distinguir mayúsculas ("ab 123 cd" encuentra AB123CD).
        String patente = normalizarPatente(q);
        List<Camion> camiones = flota.stream().filter(c -> c.disponible() == disponibles)
                .filter(c -> patente.isEmpty() || normalizarPatente(c.patente()).contains(patente))
                .sorted(comparador).toList();
        long cantidadDisponibles = flota.stream().filter(Camion::disponible).count();
        model.addAttribute("vista", disponibles ? "disponibles" : "no-disponibles");
        model.addAttribute("pestanasCamiones", List.of(
                com.donatrack.cliente.web.Pestanas.pestana(pedido, "vista", "disponibles", "Disponibles", cantidadDisponibles, "truck"),
                com.donatrack.cliente.web.Pestanas.pestana(pedido, "vista", "no-disponibles", "No disponibles",
                        flota.size() - cantidadDisponibles, "clock")));
        model.addAttribute("ordenamiento", ordenamiento);
        model.addAttribute("busqueda", q);
        int porPagina = com.donatrack.cliente.web.Paginacion.tamanioValido(tamanio);
        model.addAttribute("camiones", com.donatrack.cliente.web.Paginacion.recortar(camiones, pagina, porPagina));
        model.addAttribute("paginacion", com.donatrack.cliente.web.Paginacion.deLista(camiones, pagina, porPagina, pedido));
        model.addAttribute("nombresChoferes", nombresChoferes());
        return "admin/camiones/lista";
    }

    @GetMapping("/admin/camiones/nuevo")
    public String nuevo(Model model) {
        prepararFormulario(model, Map.of("disponible", "true"), null, List.of());
        return "admin/camiones/formulario";
    }

    @PostMapping("/admin/camiones/nuevo")
    public String crear(@RequestParam Map<String, String> datos,
                        @RequestParam(name = "choferes", required = false) List<String> choferes,
                        Model model, RedirectAttributes redirect) {
        Map<String, String> errores = validar(datos, null);
        if (!errores.isEmpty()) {
            prepararFormulario(model, datos, null, choferes);
            model.addAttribute("errores", errores);
            AdminVista.avisar(model, "danger", "No se agregó el camión.", "Revisá los campos marcados.");
            return "admin/camiones/formulario";
        }
        api.agregarCamion(desde(datos.get("patente").trim().toUpperCase(), datos, choferes));
        AdminVista.avisar(redirect, "success", "Camión " + datos.get("patente").toUpperCase() + " agregado a la flota.", null);
        return "redirect:/admin/camiones";
    }

    @GetMapping("/admin/camiones/{patente}/editar")
    public String editar(@PathVariable String patente, Model model) {
        Camion camion = buscar(patente);
        prepararFormulario(model, Map.of(
                "patente", camion.patente(),
                "volumen", numero(camion.volumen()),
                "altura", numero(camion.altura()),
                "peso", numero(camion.peso()),
                "disponible", String.valueOf(camion.disponible())), camion, camion.choferes());
        return "admin/camiones/formulario";
    }

    @PostMapping("/admin/camiones/{patente}/editar")
    public String guardar(@PathVariable String patente, @RequestParam Map<String, String> datos,
                          @RequestParam(name = "choferes", required = false) List<String> choferes,
                          Model model, RedirectAttributes redirect) {
        Camion camion = buscar(patente);
        Map<String, String> conPatente = new LinkedHashMap<>(datos);
        conPatente.put("patente", camion.patente());
        Map<String, String> errores = validar(conPatente, camion);
        if (!errores.isEmpty()) {
            prepararFormulario(model, conPatente, camion, choferes);
            model.addAttribute("errores", errores);
            AdminVista.avisar(model, "danger", "No se guardaron los cambios.", "Revisá los campos marcados.");
            return "admin/camiones/formulario";
        }
        api.modificarCamion(desde(camion.patente(), datos, choferes));
        AdminVista.avisar(redirect, "success", "Camión " + camion.patente() + " actualizado.", null);
        return "redirect:/admin/camiones";
    }

    @PostMapping("/admin/camiones/{patente}/baja")
    public String darDeBaja(@PathVariable String patente, RedirectAttributes redirect) {
        Camion camion = buscar(patente);
        api.eliminarCamion(camion.patente());
        AdminVista.avisar(redirect, "success", "Camión " + camion.patente() + " dado de baja.",
                "Ya no se le asignan nuevas rutas.");
        return "redirect:/admin/camiones";
    }

    /** Acción rápida del listado: marcar un camión como disponible o no disponible sin pasar por el formulario. */
    @PostMapping("/admin/camiones/{patente}/disponibilidad")
    public String cambiarDisponibilidad(@PathVariable String patente, @RequestParam boolean disponible,
                                        RedirectAttributes redirect) {
        Camion camion = buscar(patente);
        api.modificarCamion(new Camion(camion.patente(), camion.volumen(), camion.altura(), camion.peso(), disponible));
        AdminVista.avisar(redirect, "success",
                "Camión " + camion.patente() + (disponible ? " disponible." : " no disponible."),
                disponible ? "Vuelve a recibir rutas." : "Sigue en la flota, pero no recibe rutas nuevas.");
        return "redirect:/admin/camiones" + (disponible ? "" : "?vista=no-disponibles");
    }

    private Camion buscar(String patente) {
        return api.camion(patente).orElseThrow(() -> noEncontrado("No se encontró el camión."));
    }

    private static String normalizarPatente(String patente) {
        return patente == null ? "" : patente.replaceAll("[\\s-]", "").toUpperCase();
    }

    /** Id → nombre de cada chofer (para mostrar quién maneja cada camión). */
    private Map<String, String> nombresChoferes() {
        Map<String, String> nombres = new LinkedHashMap<>();
        api.choferes().forEach(c -> nombres.put(c.id(), c.nombre()));
        return nombres;
    }

    private void prepararFormulario(Model model, Map<String, String> datos, Camion editado, List<String> seleccionados) {
        AdminVista.preparar(model, AdminVista.CAMIONES);
        model.addAttribute("choferes", api.choferes());
        model.addAttribute("choferesSeleccionados", seleccionados == null ? List.of() : seleccionados);
        model.addAttribute("datos", datos);
        model.addAttribute("camionEditado", editado);
        model.addAttribute("accionFormulario", editado == null
                ? "/admin/camiones/nuevo" : "/admin/camiones/" + editado.patente() + "/editar");
        model.addAttribute("opcionesDisponibilidad", List.of(
                new Opcion("true", "Disponible"), new Opcion("false", "No disponible")));
    }

    private Map<String, String> validar(Map<String, String> datos, Camion editado) {
        Map<String, String> errores = new LinkedHashMap<>();
        String patente = datos.get("patente");
        if (!tieneValor(patente)) {
            errores.put("patente", "Ingresá la patente.");
        } else if (editado == null && api.camion(patente.trim()).isPresent()) {
            errores.put("patente", "Ya hay un camión con la patente " + patente.toUpperCase() + ".");
        }
        positivo(errores, datos, "volumen", "El volumen tiene que ser un número mayor a cero.");
        positivo(errores, datos, "altura", "La altura tiene que ser un número mayor a cero.");
        positivo(errores, datos, "peso", "El peso máximo tiene que ser un número mayor a cero.");
        return errores;
    }

    private static void positivo(Map<String, String> errores, Map<String, String> datos, String campo, String mensaje) {
        try {
            if (Double.parseDouble(datos.getOrDefault(campo, "").replace(',', '.')) <= 0) {
                errores.put(campo, mensaje);
            }
        } catch (NumberFormatException e) {
            errores.put(campo, mensaje);
        }
    }

    /**
     * Los choferes solo se mandan si el formulario los mostró (campo oculto conChoferes): si autenticación no respondió
     * y no se pudieron listar, la lista del camión queda como estaba en lugar de borrarse.
     */
    private static Camion desde(String patente, Map<String, String> datos, List<String> choferes) {
        List<String> idsChoferes = datos.containsKey("conChoferes") ? (choferes == null ? List.of() : choferes) : null;
        return new Camion(patente, decimal(datos.get("volumen")), decimal(datos.get("altura")), decimal(datos.get("peso")),
                !"false".equals(datos.get("disponible")), idsChoferes);
    }

    private static double decimal(String texto) {
        return Double.parseDouble(texto.replace(',', '.'));
    }

    private static String numero(double valor) {
        return valor == Math.rint(valor) ? String.valueOf((long) valor) : String.valueOf(valor);
    }

}
