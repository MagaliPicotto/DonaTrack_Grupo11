package com.donatrack.cliente.web.admin;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;

import com.donatrack.cliente.ui.Ui.Opcion;
import com.donatrack.cliente.web.admin.AdminDatos.Donacion;
import com.donatrack.cliente.web.admin.AdminDatos.Donante;

/**
 * Donaciones: listado con filtros, registro manual, detalle con historial, entrega fallida,
 * marcar vencida y revisión de entregas no recibidas (bocetos 36 a 40, 43 y 44; R15, R16 y E3).
 * Las acciones no guardan nada: redirigen con un aviso de muestra.
 */
@Controller
public class AdminDonacionesController {

    private static final int DIAS_MINIMOS_VENCIMIENTO = 7;
    private static final int UNIDADES_POR_LOTE = 50;

    // ------------------------------------------------------------ listado

    @GetMapping("/admin/donaciones")
    public String listado(@RequestParam(required = false) String estado,
                          @RequestParam(required = false) String categoria,
                          @RequestParam(required = false) String vencimiento,
                          Model model, HttpSession sesion) {
        AdminVista.preparar(model, AdminVista.DONACIONES);
        LocalDate hoy = LocalDate.now();
        Stream<Donacion> filtradas = AdminDatos.donaciones().stream();
        if (tieneValor(estado)) {
            filtradas = filtradas.filter(d -> d.estado().name().equals(estado));
        }
        if (tieneValor(categoria)) {
            filtradas = filtradas.filter(d -> d.categoria().equals(categoria));
        }
        if ("vencidas".equals(vencimiento)) {
            filtradas = filtradas.filter(Donacion::vencida);
        } else if ("proximos-30".equals(vencimiento)) {
            filtradas = filtradas.filter(d -> d.vencimiento() != null && !d.vencida() && !d.vencimiento().isAfter(hoy.plusDays(30)));
        } else if ("mas-30".equals(vencimiento)) {
            filtradas = filtradas.filter(d -> d.vencimiento() != null && d.vencimiento().isAfter(hoy.plusDays(30)));
        } else if ("sin-vencimiento".equals(vencimiento)) {
            filtradas = filtradas.filter(d -> d.vencimiento() == null);
        }
        List<Donacion> resultado = filtradas.toList();

        model.addAttribute("donaciones", resultado);
        model.addAttribute("totalDonaciones", AdminDatos.donaciones().size());
        model.addAttribute("filtroEstado", estado);
        model.addAttribute("filtroCategoria", categoria);
        model.addAttribute("filtroVencimiento", vencimiento);
        model.addAttribute("hayFiltros", tieneValor(estado) || tieneValor(categoria) || tieneValor(vencimiento));
        model.addAttribute("opcionesEstado", AdminDatos.opcionesEstado());
        model.addAttribute("opcionesCategoria", CategoriasDemo.de(sesion).opcionesCategoria());
        model.addAttribute("opcionesVencimiento", List.of(
                new Opcion("vencidas", "Vencidas"),
                new Opcion("proximos-30", "Vencen en 30 días o menos"),
                new Opcion("mas-30", "Vencen en más de 30 días"),
                new Opcion("sin-vencimiento", "Sin vencimiento")));
        return "admin/donaciones/lista";
    }

    // ------------------------------------------------------------ registro manual (R15)

    @GetMapping("/admin/donaciones/nueva")
    public String nueva(@RequestParam(required = false) String donante, Model model, HttpSession sesion) {
        AdminVista.preparar(model, AdminVista.DONACIONES);
        if (!tieneValor(donante)) {
            model.addAttribute("paso", 1);
            model.addAttribute("opcionesDonante", AdminDatos.opcionesDonante());
            return "admin/donaciones/nueva";
        }
        Donante elegido = AdminDatos.donante(donante).orElseThrow(() -> noEncontrado("No se encontró el donante."));
        prepararPasoBien(model, elegido, Map.of(), CategoriasDemo.de(sesion));
        return "admin/donaciones/nueva";
    }

    @PostMapping("/admin/donaciones/nueva")
    public String registrar(@RequestParam String donante,
                            @RequestParam Map<String, String> datos,
                            Model model,
                            HttpSession sesion,
                            RedirectAttributes redirect) {
        Donante elegido = AdminDatos.donante(donante).orElseThrow(() -> noEncontrado("No se encontró el donante."));
        Map<String, String> errores = validarBien(datos, elegido);
        if (!errores.isEmpty()) {
            AdminVista.preparar(model, AdminVista.DONACIONES);
            model.addAttribute("errores", errores);
            prepararPasoBien(model, elegido, datos, CategoriasDemo.de(sesion));
            AdminVista.avisar(model, "danger", "No se pudo registrar la donación.", "Revisá los campos marcados.");
            return "admin/donaciones/nueva";
        }
        String[] sub = datos.get("subcategoria").split("\\|");
        int cantidad = (int) Math.ceil(Double.parseDouble(datos.get("cantidad").replace(',', '.')));
        redirect.addFlashAttribute("lotes", lotes(sub[0], sub[1], cantidad, datos.get("vencimiento")));
        redirect.addFlashAttribute("donanteRegistrado", elegido.nombre());
        AdminVista.avisar(redirect, "success", "Donación registrada correctamente.",
                "Se notificó a " + elegido.nombre() + " por " + elegido.contactoPredeterminado() + ".");
        return "redirect:/admin/donaciones/nueva/resultado";
    }

    @GetMapping("/admin/donaciones/nueva/resultado")
    public String resultado(Model model) {
        if (!model.containsAttribute("lotes")) {
            return "redirect:/admin/donaciones/nueva";
        }
        AdminVista.preparar(model, AdminVista.DONACIONES);
        model.addAttribute("paso", 3);
        model.addAttribute("estadoInicial", EstadoDonacion.EN_DEPOSITO);
        return "admin/donaciones/nueva";
    }

    private void prepararPasoBien(Model model, Donante elegido, Map<String, String> datos, CategoriasDemo catalogo) {
        model.addAttribute("paso", 2);
        model.addAttribute("donanteElegido", elegido);
        model.addAttribute("datos", datos);
        model.addAttribute("opcionesRepresentante", elegido.representantes().stream()
                .map(r -> new Opcion(r.documento(), r.nombre() + " · " + r.cargo())).toList());
        model.addAttribute("opcionesSubcategoria", catalogo.opcionesSubcategoria());
        model.addAttribute("opcionesUnidad", AdminDatos.opcionesUnidad());
        model.addAttribute("opcionesCondicion", List.of(new Opcion("false", "Nuevo"), new Opcion("true", "Usado")));
        model.addAttribute("vencimientoMinimo", LocalDate.now().plusDays(DIAS_MINIMOS_VENCIMIENTO));
    }

    /** Validaciones de formulario (las reglas de negocio las vuelve a aplicar el servicio de donaciones). */
    private Map<String, String> validarBien(Map<String, String> datos, Donante elegido) {
        Map<String, String> errores = new LinkedHashMap<>();
        String subcategoria = datos.get("subcategoria");
        if (!tieneValor(subcategoria) || !subcategoria.contains("|")) {
            errores.put("subcategoria", "Elegí la subcategoría del bien.");
        }
        if (elegido.juridica() && !tieneValor(datos.get("representante"))) {
            errores.put("representante", "Elegí el representante que entrega la donación.");
        }
        String descripcion = datos.get("descripcion");
        if (!tieneValor(descripcion) || descripcion.length() > 50) {
            errores.put("descripcion", "La descripción es obligatoria y puede tener hasta 50 caracteres.");
        }
        try {
            if (Double.parseDouble(datos.getOrDefault("cantidad", "").replace(',', '.')) <= 0) {
                errores.put("cantidad", "La cantidad tiene que ser mayor a cero.");
            }
        } catch (NumberFormatException e) {
            errores.put("cantidad", "Ingresá la cantidad en números.");
        }
        if (tieneValor(subcategoria) && subcategoria.startsWith("Alimentos|")) {
            String fecha = datos.get("vencimiento");
            if (!tieneValor(fecha)) {
                errores.put("vencimiento", "Los alimentos necesitan fecha de vencimiento.");
            } else {
                try {
                    if (LocalDate.parse(fecha).isBefore(LocalDate.now().plusDays(DIAS_MINIMOS_VENCIMIENTO))) {
                        errores.put("vencimiento", "Los alimentos tienen que vencer en " + DIAS_MINIMOS_VENCIMIENTO + " días o más.");
                    }
                } catch (java.time.format.DateTimeParseException e) {
                    errores.put("vencimiento", "Ingresá una fecha válida.");
                }
            }
        } else if (!tieneValor(datos.get("usado"))) {
            errores.put("usado", "Indicá si el bien es nuevo o usado.");
        }
        return errores;
    }

    /** Vista previa de la segmentación en lotes (en la API la devuelve POST /donantes/{id}/donaciones). */
    private List<Map<String, String>> lotes(String categoria, String subcategoria, int cantidad, String vencimiento) {
        List<Map<String, String>> lotes = new ArrayList<>();
        int numero = 2049;
        for (int restante = cantidad; restante > 0; restante -= UNIDADES_POR_LOTE) {
            int enLote = Math.min(restante, UNIDADES_POR_LOTE);
            String detalle = enLote + " unidades" + (tieneValor(vencimiento) ? " · Vence " + LocalDate.parse(vencimiento).format(
                    java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "");
            lotes.add(Map.of("codigo", "DON-" + numero++, "bien", categoria + " · " + subcategoria, "detalle", detalle));
        }
        return lotes;
    }

    // ------------------------------------------------------------ detalle, entrega fallida y vencida

    @GetMapping("/admin/donaciones/{codigo}")
    public String detalle(@PathVariable String codigo, Model model) {
        AdminVista.preparar(model, AdminVista.DONACIONES);
        Donacion donacion = AdminDatos.donacion(codigo).orElseThrow(() -> noEncontrado("No se encontró la donación."));
        model.addAttribute("donacion", donacion);
        model.addAttribute("historial", AdminDatos.historial(donacion));
        return "admin/donaciones/detalle";
    }

    @PostMapping("/admin/donaciones/{codigo}/entrega-fallida")
    public String entregaFallida(@PathVariable String codigo,
                                 @RequestParam(required = false) String justificacion,
                                 Model model,
                                 RedirectAttributes redirect) {
        Donacion donacion = AdminDatos.donacion(codigo).orElseThrow(() -> noEncontrado("No se encontró la donación."));
        if (!tieneValor(justificacion) || justificacion.length() > 50) {
            AdminVista.preparar(model, AdminVista.DONACIONES);
            model.addAttribute("donacion", donacion);
            model.addAttribute("historial", AdminDatos.historial(donacion));
            model.addAttribute("errores", Map.of("justificacion", "La justificación es obligatoria y puede tener hasta 50 caracteres."));
            AdminVista.avisar(model, "danger", "No se registró la entrega fallida.", "Contá brevemente qué pasó con la entrega.");
            return "admin/donaciones/detalle";
        }
        AdminVista.avisar(redirect, "success", "Entrega fallida registrada en " + donacion.codigo() + ".",
                "Se notificó al donante y a " + donacion.entidad() + ". El caso quedó en Entregas fallidas.");
        return "redirect:/admin/donaciones/" + donacion.codigo();
    }

    @PostMapping("/admin/donaciones/{codigo}/vencida")
    public String marcarVencida(@PathVariable String codigo, RedirectAttributes redirect) {
        Donacion donacion = AdminDatos.donacion(codigo).orElseThrow(() -> noEncontrado("No se encontró la donación."));
        AdminVista.avisar(redirect, "success", donacion.codigo() + " marcada como vencida.",
                "Ya no aparece entre las donaciones pendientes de asignación.");
        return "redirect:/admin/donaciones";
    }

    // ------------------------------------------------------------ entregas no recibidas (E3)

    @GetMapping("/admin/entregas-fallidas")
    public String entregasFallidas(Model model) {
        AdminVista.preparar(model, AdminVista.DONACIONES);
        model.addAttribute("fallidas", AdminDatos.entregasFallidas());
        return "admin/donaciones/entregas-fallidas";
    }

    @PostMapping("/admin/entregas-fallidas/{codigo}/devolver")
    public String devolverAlDeposito(@PathVariable String codigo, RedirectAttributes redirect) {
        Donacion donacion = AdminDatos.donacion(codigo).orElseThrow(() -> noEncontrado("No se encontró la donación."));
        AdminVista.avisar(redirect, "success", donacion.codigo() + " volvió al depósito.",
                "Ya podés asignarla de nuevo desde Asignación.");
        return "redirect:/admin/entregas-fallidas";
    }

    // ------------------------------------------------------------ utilidades

    static boolean tieneValor(String valor) {
        return valor != null && !valor.isBlank();
    }

    static ResponseStatusException noEncontrado(String mensaje) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, mensaje);
    }

}
