package com.donatrack.cliente.web.admin;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import com.donatrack.cliente.ui.Ui.Opcion;
import com.donatrack.cliente.web.Paginacion;
import com.donatrack.cliente.web.admin.AdminApi.FiltroDonaciones;
import com.donatrack.cliente.web.admin.AdminApi.Pagina;
import com.donatrack.cliente.web.admin.AdminDatos.Donacion;
import com.donatrack.cliente.web.admin.AdminDatos.Donante;

/**
 * Donaciones: listado con filtros, registro manual, detalle con historial, entrega fallida,
 * marcar vencida y revisión de entregas no recibidas (bocetos 36 a 40, 43 y 44; R15, R16 y E3).
 * Las acciones no guardan nada: redirigen con un aviso de muestra.
 */
@Controller
public class AdminDonacionesController {

    private final AdminApi api;

    public AdminDonacionesController(AdminApi api) {
        this.api = api;
    }

    private static final int DIAS_MINIMOS_VENCIMIENTO = 7;
    
    // ------------------------------------------------------------ listado

    @GetMapping("/admin/donaciones")
    public String listado(@RequestParam(required = false) String estado,
                          @RequestParam(required = false) String categoria,
                          @RequestParam(required = false) String vencimiento,
                          @RequestParam(defaultValue = "0") int pagina,
                          @RequestParam(required = false) Integer tamanio,
                          @RequestParam(required = false) String orden,
                          @RequestParam(required = false) String direccion,
                          Model model, HttpServletRequest pedido) {
        AdminVista.preparar(model, AdminVista.DONACIONES);
        // Los filtros y la paginación los resuelve el servicio de donaciones: acá llega una sola página.
        int porPagina = Paginacion.tamanioValido(tamanio);
        com.donatrack.cliente.web.Ordenamiento ordenamiento = com.donatrack.cliente.web.Ordenamiento.de(orden, direccion,
                java.util.Set.of("descripcion", "categoria", "vencimiento", "estado", "fecha"), pedido);
        Pagina<Donacion> resultado = api.donaciones(new FiltroDonaciones(estado, categoria, vencimiento),
                new AdminApi.Orden(ordenamiento.campo(), ordenamiento.direccion()), pagina, porPagina);
        model.addAttribute("ordenamiento", ordenamiento);

        model.addAttribute("donaciones", resultado.contenido());
        model.addAttribute("totalDonaciones", resultado.totalElementos());
        model.addAttribute("paginacion", Paginacion.de(pagina, resultado.totalPaginas(), resultado.totalElementos(),
                porPagina, pedido));
        model.addAttribute("filtroEstado", estado);
        model.addAttribute("filtroCategoria", categoria);
        model.addAttribute("filtroVencimiento", vencimiento);
        model.addAttribute("hayFiltros", tieneValor(estado) || tieneValor(categoria) || tieneValor(vencimiento));
        model.addAttribute("opcionesEstado", AdminDatos.opcionesEstado());
        model.addAttribute("opcionesCategoria", new CatalogoCategorias(api.categorias()).opcionesCategoria());
        model.addAttribute("opcionesVencimiento", List.of(
                new Opcion("vencidas", "Vencidas"),
                new Opcion("proximos-30", "Vencen en 30 días o menos"),
                new Opcion("mas-30", "Vencen en más de 30 días"),
                new Opcion("sin-vencimiento", "Sin vencimiento")));
        return "admin/donaciones/lista";
    }

    // ------------------------------------------------------------ registro manual (R15)

    private static final int RESULTADOS_BUSQUEDA_DONANTE = 10;

    @GetMapping("/admin/donaciones/nueva")
    public String nueva(@RequestParam(required = false) String donante, @RequestParam(required = false) String q,
                        Model model, HttpSession sesion) {
        AdminVista.preparar(model, AdminVista.DONACIONES);
        if (!tieneValor(donante)) {
            // Con miles de donantes no se listan todos: se busca en el servicio (nombre, razón social o documento).
            model.addAttribute("paso", 1);
            String busqueda = q == null ? "" : q.trim();
            model.addAttribute("busquedaDonante", busqueda);
            model.addAttribute("resultadosDonante", busqueda.length() < 2 ? List.of()
                    : api.donantes(busqueda, "activos", AdminApi.Orden.NINGUNO, 0, RESULTADOS_BUSQUEDA_DONANTE).contenido());
            return "admin/donaciones/nueva";
        }
        Donante elegido = api.donante(donante).orElseThrow(() -> noEncontrado("No se encontró el donante."));
        prepararPasoBien(model, elegido, Map.of(), new CatalogoCategorias(api.categorias()));
        return "admin/donaciones/nueva";
    }

    @PostMapping("/admin/donaciones/nueva")
    public String registrar(@RequestParam String donante,
                            @RequestParam Map<String, String> datos,
                            Model model,
                            HttpSession sesion,
                            RedirectAttributes redirect) {
        Donante elegido = api.donante(donante).orElseThrow(() -> noEncontrado("No se encontró el donante."));
        Map<String, String> errores = validarBien(datos, elegido);
        if (!errores.isEmpty()) {
            AdminVista.preparar(model, AdminVista.DONACIONES);
            model.addAttribute("errores", errores);
            prepararPasoBien(model, elegido, datos, new CatalogoCategorias(api.categorias()));
            AdminVista.avisar(model, "danger", "No se pudo registrar la donación.", "Revisá los campos marcados.");
            return "admin/donaciones/nueva";
        }
        String[] sub = datos.get("subcategoria").split("\\|");
        String unidad = tieneValor(datos.get("unidad")) ? datos.get("unidad") : "UNIDAD";
        String vencimiento = tieneValor(datos.get("vencimiento")) ? datos.get("vencimiento") : null;
        Boolean usado = tieneValor(datos.get("usado")) ? Boolean.valueOf(datos.get("usado")) : null;
        float cantidad = Float.parseFloat(datos.get("cantidad").replace(',', '.'));
        String documento = datos.get("representante");
        List<Map<String, String>> generadas = api.registrarDonacion(elegido.id(), new AdminApi.NuevaDonacion(sub[0], sub[1],
                unidad, datos.get("descripcion"), cantidad, vencimiento, usado, "DNI", documento));
        List<Map<String, String>> lotes = new ArrayList<>();
        for (Map<String, String> g : generadas) {
            String id = g.get("id");
            lotes.add(Map.of("id", id, "codigo", "D-" + id.substring(0, 8).toUpperCase(), "bien", sub[0] + " · " + sub[1],
                    "detalle", cantidad + " " + unidad.toLowerCase() + (vencimiento != null ? " · Vence " + LocalDate.parse(vencimiento)
                            .format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "")));
        }
        redirect.addFlashAttribute("lotes", lotes);
        redirect.addFlashAttribute("donanteRegistrado", elegido.nombre());
        AdminVista.avisar(redirect, "success", "Donación registrada correctamente.",
                "Se notificó a " + elegido.nombre() + " por su medio de contacto predeterminado.");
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

    private void prepararPasoBien(Model model, Donante elegido, Map<String, String> datos, CatalogoCategorias catalogo) {
        model.addAttribute("paso", 2);
        model.addAttribute("donanteElegido", elegido);
        model.addAttribute("datos", datos);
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
            errores.put("representante", "Ingresá el DNI del representante que entrega la donación.");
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

    // ------------------------------------------------------------ detalle, entrega fallida y vencida

    @GetMapping("/admin/donaciones/{codigo}")
    public String detalle(@PathVariable String codigo, Model model) {
        AdminVista.preparar(model, AdminVista.DONACIONES);
        AdminApi.DetalleDonacion detalle = api.detalle(codigo).orElseThrow(() -> noEncontrado("No se encontró la donación."));
        model.addAttribute("donacion", detalle.donacion());
        model.addAttribute("historial", detalle.historial());
        return "admin/donaciones/detalle";
    }

    @PostMapping("/admin/donaciones/{codigo}/entrega-fallida")
    public String entregaFallida(@PathVariable String codigo,
                                 @RequestParam(required = false) String justificacion,
                                 Model model,
                                 RedirectAttributes redirect) {
        Donacion donacion = api.donacion(codigo).orElseThrow(() -> noEncontrado("No se encontró la donación."));
        if (!tieneValor(justificacion) || justificacion.length() > 50) {
            AdminVista.preparar(model, AdminVista.DONACIONES);
            model.addAttribute("donacion", donacion);
            model.addAttribute("historial", api.historial(donacion.id()));
            model.addAttribute("errores", Map.of("justificacion", "La justificación es obligatoria y puede tener hasta 50 caracteres."));
            AdminVista.avisar(model, "danger", "No se registró la entrega fallida.", "Contá brevemente qué pasó con la entrega.");
            return "admin/donaciones/detalle";
        }
        api.registrarEntregaFallida(donacion.id(), justificacion.trim());
        AdminVista.avisar(redirect, "success", "Entrega fallida registrada en " + donacion.codigo() + ".",
                "Se notificó al donante y a " + donacion.entidad() + ". El caso quedó en Entregas fallidas.");
        return "redirect:/admin/donaciones/" + donacion.id();
    }

    @PostMapping("/admin/donaciones/{codigo}/vencida")
    public String marcarVencida(@PathVariable String codigo, RedirectAttributes redirect) {
        Donacion donacion = api.donacion(codigo).orElseThrow(() -> noEncontrado("No se encontró la donación."));
        api.marcarVencida(donacion.id());
        AdminVista.avisar(redirect, "success", donacion.codigo() + " marcada como vencida.",
                "Ya no aparece entre las donaciones pendientes de asignación.");
        return "redirect:/admin/donaciones";
    }

    // ------------------------------------------------------------ entregas no recibidas (E3)

    @GetMapping("/admin/entregas-fallidas")
    public String entregasFallidas(Model model) {
        AdminVista.preparar(model, AdminVista.DONACIONES);
        model.addAttribute("fallidas", api.entregasFallidas());
        return "admin/donaciones/entregas-fallidas";
    }

    @PostMapping("/admin/entregas-fallidas/{codigo}/devolver")
    public String devolverAlDeposito(@PathVariable String codigo, RedirectAttributes redirect) {
        Donacion donacion = api.donacion(codigo).orElseThrow(() -> noEncontrado("No se encontró la donación."));
        api.devolverAlDeposito(donacion.id());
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
