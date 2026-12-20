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
import com.donatrack.cliente.web.admin.AdminApi.SubcategoriaInfo;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartRequest;

/**
 * Donaciones: listado con filtros, registro manual, detalle con historial, entrega fallida,
 * marcar vencida y revisión de entregas no recibidas (bocetos 36 a 40, 43 y 44; R15, R16 y E3).
 * Las acciones no guardan nada: redirigen con un aviso de muestra.
 */
@Controller
public class AdminDonacionesController {

    private final AdminApi api;

    /** Base pública de donaciones: las fotos de los bienes se ven en {base}/fotos/bienes/{nombre}. */
    @org.springframework.beans.factory.annotation.Value("${app.donaciones.public-url:}")
    private String urlPublicaDonaciones = "";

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
        model.addAttribute("sinLlegada", api.sinLlegadaDelCamion(resultado.contenido()));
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
        prepararPasoBien(model, elegido, Map.of(), List.of(), api.subcategoriasInfo());
        return "admin/donaciones/nueva";
    }

    /**
     * Registra la donación con todos sus bienes en una sola carga (el formulario los arma como un carrito). Los bienes
     * llegan como bienes[i].campo y sus fotos como foto{i}; el servicio de donaciones la segmenta por subcategoría.
     */
    @PostMapping("/admin/donaciones/nueva")
    public String registrar(@RequestParam String donante,
                            @RequestParam Map<String, String> datos,
                            HttpServletRequest pedido,
                            Model model,
                            RedirectAttributes redirect) {
        Donante elegido = api.donante(donante).orElseThrow(() -> noEncontrado("No se encontró el donante."));
        List<SubcategoriaInfo> infos = api.subcategoriasInfo();
        Map<String, SubcategoriaInfo> porClave = porClave(infos);
        List<Map<String, String>> bienes = bienesDe(datos);
        Map<String, String> errores = new LinkedHashMap<>();
        List<String> erroresBienes = new ArrayList<>();
        validarDonacion(datos, elegido, errores);
        for (int i = 0; i < bienes.size(); i++) {
            String error = validarBien(bienes.get(i), porClave);
            if (error != null) {
                erroresBienes.add("Bien " + (i + 1) + " (" + bienes.get(i).getOrDefault("descripcion", "") + "): " + error);
            }
        }
        if (bienes.isEmpty()) {
            erroresBienes.add("Agregá al menos un bien a la donación.");
        }
        if (!errores.isEmpty() || !erroresBienes.isEmpty()) {
            AdminVista.preparar(model, AdminVista.DONACIONES);
            model.addAttribute("errores", errores);
            model.addAttribute("erroresBienes", erroresBienes);
            prepararPasoBien(model, elegido, datos, bienes, infos);
            AdminVista.avisar(model, "danger", "No se pudo registrar la donación.",
                    "Revisá los datos marcados. Si cargaste fotos, volvé a subirlas.");
            return "admin/donaciones/nueva";
        }

        // Spring Security envuelve el pedido: el multipart es el pedido original.
        MultipartRequest archivos = org.springframework.web.util.WebUtils.getNativeRequest(pedido, MultipartRequest.class);
        List<AdminApi.NuevoBien> nuevos = new ArrayList<>();
        for (int i = 0; i < bienes.size(); i++) {
            Map<String, String> b = bienes.get(i);
            SubcategoriaInfo info = porClave.get(b.get("subcategoria"));
            String dato = info.datoRequerido();
            nuevos.add(new AdminApi.NuevoBien(info.categoria(), info.nombre(), info.unidad(), b.get("descripcion").trim(),
                    Float.parseFloat(b.get("cantidad").replace(',', '.')),
                    "VENCIMIENTO".equals(dato) ? b.get("vencimiento") : null,
                    "ESTADO".equals(dato) ? Boolean.valueOf(b.get("usado")) : null,
                    foto(archivos, "foto" + i)));
        }
        List<Map<String, String>> generadas = api.registrarDonacion(elegido.id(), new AdminApi.NuevaDonacion(
                datos.get("descripcion").trim(), "DNI", datos.get("representante"), nuevos));

        Map<String, String> unidades = new LinkedHashMap<>();
        infos.forEach(i -> unidades.put(i.nombre(), i.unidad()));
        List<Map<String, String>> lotes = new ArrayList<>();
        for (Map<String, String> g : generadas) {
            String id = g.get("id");
            String sub = g.getOrDefault("subcategoria", "");
            String bien = sub.isBlank() ? "Donación" : g.getOrDefault("categoria", "") + " · " + sub;
            String detalle = g.getOrDefault("cantidad", "").isBlank() ? ""
                    : AdminDatos.cantidad(g.get("cantidad")) + " " + AdminDatos.unidadEtiqueta(unidades.getOrDefault(sub, "UNIDAD"));
            String vence = g.getOrDefault("vencimiento", "");
            if (!vence.isBlank()) {
                detalle += " · Vence " + LocalDate.parse(vence).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            }
            lotes.add(Map.of("id", id, "codigo", "D-" + id.substring(0, 8).toUpperCase(), "bien", bien, "detalle", detalle));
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

    private static final com.fasterxml.jackson.databind.ObjectMapper JSON = new com.fasterxml.jackson.databind.ObjectMapper();
    private static final int LARGO_DESCRIPCION = 50;

    private void prepararPasoBien(Model model, Donante elegido, Map<String, String> datos, List<Map<String, String>> bienes,
                                  List<SubcategoriaInfo> infos) {
        model.addAttribute("paso", 2);
        model.addAttribute("donanteElegido", elegido);
        model.addAttribute("datos", datos);
        model.addAttribute("opcionesSubcategoria", infos.stream()
                .map(i -> new Opcion(clave(i), i.categoria() + " › " + i.nombre())).toList());
        model.addAttribute("opcionesUnidad", AdminDatos.opcionesUnidad());
        model.addAttribute("opcionesCondicion", List.of(new Opcion("false", "Nuevo"), new Opcion("true", "Usado")));
        model.addAttribute("vencimientoMinimo", LocalDate.now().plusDays(DIAS_MINIMOS_VENCIMIENTO));
        // Lo que pide cada subcategoría (para mostrar solo los campos que hacen falta) y los bienes ya cargados.
        Map<String, Map<String, String>> subcategorias = new LinkedHashMap<>();
        infos.forEach(i -> subcategorias.put(clave(i), Map.of("etiqueta", i.categoria() + " › " + i.nombre(),
                "subcategoria", i.nombre(), "unidad", i.unidad(), "unidadEtiqueta", AdminDatos.unidadEtiqueta(i.unidad()),
                "dato", i.datoRequerido())));
        model.addAttribute("subcategoriasJson", json(subcategorias));
        model.addAttribute("bienesJson", json(bienes));
    }

    /** JSON seguro para incrustar en un script (sin cierres de etiqueta). */
    private static String json(Object valor) {
        try {
            return JSON.writeValueAsString(valor).replace("<", "\\u003c");
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            return "null";
        }
    }

    private static String clave(SubcategoriaInfo i) {
        return i.categoria() + "|" + i.nombre();
    }

    private static Map<String, SubcategoriaInfo> porClave(List<SubcategoriaInfo> infos) {
        Map<String, SubcategoriaInfo> mapa = new LinkedHashMap<>();
        infos.forEach(i -> mapa.put(clave(i), i));
        return mapa;
    }

    private static final java.util.regex.Pattern CAMPO_BIEN = java.util.regex.Pattern.compile("bienes\\[(\\d+)]\\.(\\w+)");

    /** Los bienes del formulario (bienes[i].campo), en el orden en que se cargaron. */
    static List<Map<String, String>> bienesDe(Map<String, String> datos) {
        java.util.TreeMap<Integer, Map<String, String>> porIndice = new java.util.TreeMap<>();
        datos.forEach((nombre, valor) -> {
            java.util.regex.Matcher m = CAMPO_BIEN.matcher(nombre);
            if (m.matches()) {
                porIndice.computeIfAbsent(Integer.parseInt(m.group(1)), k -> new LinkedHashMap<>()).put(m.group(2), valor);
            }
        });
        return new ArrayList<>(porIndice.values());
    }

    private static AdminApi.Foto foto(MultipartRequest archivos, String nombre) {
        MultipartFile archivo = archivos == null ? null : archivos.getFile(nombre);
        if (archivo == null || archivo.isEmpty()) {
            return null;
        }
        try {
            return new AdminApi.Foto(archivo.getOriginalFilename(), archivo.getContentType(), archivo.getBytes());
        } catch (java.io.IOException e) {
            return null;
        }
    }

    /** Validaciones de la donación en general (las reglas de negocio las vuelve a aplicar el servicio de donaciones). */
    private static void validarDonacion(Map<String, String> datos, Donante elegido, Map<String, String> errores) {
        String descripcion = datos.get("descripcion");
        if (!tieneValor(descripcion) || descripcion.trim().length() > LARGO_DESCRIPCION) {
            errores.put("descripcion", "Contá en pocas palabras qué se dona (hasta " + LARGO_DESCRIPCION + " caracteres).");
        }
        if (elegido.juridica() && !tieneValor(datos.get("representante"))) {
            errores.put("representante", "Ingresá el DNI del representante que entrega la donación.");
        }
    }

    /** Validaciones de un bien según lo que pide su subcategoría; null si está bien. */
    private static String validarBien(Map<String, String> bien, Map<String, SubcategoriaInfo> porClave) {
        SubcategoriaInfo info = porClave.get(bien.get("subcategoria"));
        if (info == null) {
            return "elegí la subcategoría.";
        }
        String descripcion = bien.get("descripcion");
        if (!tieneValor(descripcion) || descripcion.trim().length() > LARGO_DESCRIPCION) {
            return "la descripción es obligatoria y puede tener hasta " + LARGO_DESCRIPCION + " caracteres.";
        }
        try {
            double cantidad = Double.parseDouble(bien.getOrDefault("cantidad", "").replace(',', '.'));
            if (cantidad <= 0) {
                return "la cantidad tiene que ser mayor a cero.";
            }
            if ("UNIDAD".equals(info.unidad()) && cantidad != Math.floor(cantidad)) {
                return "en unidades la cantidad tiene que ser un número entero.";
            }
        } catch (NumberFormatException e) {
            return "ingresá la cantidad en números.";
        }
        if ("VENCIMIENTO".equals(info.datoRequerido())) {
            String fecha = bien.get("vencimiento");
            if (!tieneValor(fecha)) {
                return "falta la fecha de vencimiento.";
            }
            try {
                if (LocalDate.parse(fecha).isBefore(LocalDate.now().plusDays(DIAS_MINIMOS_VENCIMIENTO))) {
                    return "tiene que vencer en " + DIAS_MINIMOS_VENCIMIENTO + " días o más.";
                }
            } catch (java.time.format.DateTimeParseException e) {
                return "la fecha de vencimiento no es válida.";
            }
        }
        if ("ESTADO".equals(info.datoRequerido()) && !tieneValor(bien.get("usado"))) {
            return "indicá si es nuevo o usado.";
        }
        return null;
    }

    // ------------------------------------------------------------ detalle, entrega fallida y vencida

    @GetMapping("/admin/donaciones/{codigo}")
    public String detalle(@PathVariable String codigo, Model model) {
        AdminVista.preparar(model, AdminVista.DONACIONES);
        AdminApi.DetalleDonacion detalle = api.detalle(codigo).orElseThrow(() -> noEncontrado("No se encontró la donación."));
        model.addAttribute("donacion", detalle.donacion());
        model.addAttribute("historial", detalle.historial());
        bienes(model, detalle.donacion().id());
        model.addAttribute("entrega", api.datosEntrega(detalle.donacion()));
        String foto = detalle.donacion().estado() == EstadoDonacion.ENTREGADO ? api.fotoRecepcion(detalle.donacion().id()) : null;
        model.addAttribute("fotoRecepcion", foto == null ? null : urlPublicaDonaciones + "/fotos/recepcion/" + foto);
        return "admin/donaciones/detalle";
    }

    /** Los bienes de esta donación independiente y la base de sus fotos. */
    private void bienes(Model model, String id) {
        model.addAttribute("bienes", api.bienesDeLaDonacion(id));
        model.addAttribute("urlFotosBienes", urlPublicaDonaciones + "/fotos/bienes/");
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
            bienes(model, donacion.id());
            model.addAttribute("errores", Map.of("justificacion", "La justificación es obligatoria y puede tener hasta 50 caracteres."));
            AdminVista.avisar(model, "danger", "No se registró la entrega fallida.", "Contá brevemente qué pasó con la entrega.");
            return "admin/donaciones/detalle";
        }
        try {
            api.registrarEntregaFallida(donacion.id(), justificacion.trim());
        } catch (com.donatrack.cliente.conexiones.errores.ConexionException e) {
            // Por ejemplo, el camión todavía no pasó por esa entidad.
            AdminVista.avisar(redirect, "danger", "No se registró la entrega fallida.", e.getMessage());
            return "redirect:/admin/donaciones/" + donacion.id();
        }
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
