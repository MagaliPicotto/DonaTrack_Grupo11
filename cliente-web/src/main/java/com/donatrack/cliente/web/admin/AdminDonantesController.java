package com.donatrack.cliente.web.admin;

import static com.donatrack.cliente.web.admin.AdminDonacionesController.noEncontrado;
import static com.donatrack.cliente.web.admin.AdminDonacionesController.tieneValor;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.donatrack.cliente.ui.Ui.ItemTab;
import com.donatrack.cliente.web.admin.AdminDatos.Donante;

/**
 * Gestión de donantes: listado, alta, detalle, edición, baja e importación CSV
 * (bocetos 45 a 48, 56 y 57; R15 y R20).
 */
@Controller
public class AdminDonantesController {

    private final AdminApi api;

    public AdminDonantesController(AdminApi api) {
        this.api = api;
    }

    private static final String AGREGAR_REPRESENTANTE = "agregar-representante";

    @GetMapping("/admin/donantes")
    public String listado(@RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int pagina,
                          @RequestParam(required = false) Integer tamanio,
                          @RequestParam(defaultValue = "activos") String estado,
                          @RequestParam(required = false) String orden,
                          @RequestParam(required = false) String direccion, Model model,
                          jakarta.servlet.http.HttpServletRequest pedido) {
        AdminVista.preparar(model, AdminVista.DONANTES);
        int porPagina = com.donatrack.cliente.web.Paginacion.tamanioValido(tamanio);
        String estadoValido = "bajas".equals(estado) ? "bajas" : "activos";
        com.donatrack.cliente.web.Ordenamiento ordenamiento = com.donatrack.cliente.web.Ordenamiento.de(orden, direccion, java.util.Set.of("nombre", "documento", "tipo", "baja"), pedido);
        AdminApi.Pagina<AdminDatos.Donante> resultado = api.donantes(q, estadoValido,
                new AdminApi.Orden(ordenamiento.campo(), ordenamiento.direccion()), pagina, porPagina);
        model.addAttribute("ordenamiento", ordenamiento);
        model.addAttribute("estadoDonantes", estadoValido);
        // La otra pestaña muestra su cantidad con una consulta mínima (una página de un elemento).
        String otro = "bajas".equals(estadoValido) ? "activos" : "bajas";
        long otros = api.donantes(q, otro, AdminApi.Orden.NINGUNO, 0, 1).totalElementos();
        long activos = "activos".equals(estadoValido) ? resultado.totalElementos() : otros;
        long bajas = "bajas".equals(estadoValido) ? resultado.totalElementos() : otros;
        model.addAttribute("pestanasEstado", java.util.List.of(
                com.donatrack.cliente.web.Pestanas.pestana(pedido, "estado", "activos", "Activos", activos, "users"),
                com.donatrack.cliente.web.Pestanas.pestana(pedido, "estado", "bajas", "Dados de baja", bajas, "trash")));
        model.addAttribute("donantes", resultado.contenido());
        model.addAttribute("totalDonantes", resultado.totalElementos());
        model.addAttribute("paginacion", com.donatrack.cliente.web.Paginacion.de(pagina, resultado.totalPaginas(),
                resultado.totalElementos(), porPagina, pedido));
        model.addAttribute("busqueda", q);
        return "admin/donantes/lista";
    }

    // ------------------------------------------------------------ reactivación

    @PostMapping("/admin/donantes/{id}/reactivar")
    public String reactivar(@PathVariable String id, RedirectAttributes redirect) {
        AdminDatos.Donante donante = api.donante(id).orElseThrow(() -> noEncontrado("No se encontró el donante."));
        api.reactivarDonante(id);
        AdminVista.avisar(redirect, "success", donante.nombre() + " volvió a estar activo.",
                "Puede iniciar sesión con su cuenta de siempre y registrar nuevas donaciones.");
        return "redirect:/admin/donantes/" + id;
    }

    // ------------------------------------------------------------ alta

    @GetMapping("/admin/donantes/nuevo")
    public String nuevo(@RequestParam(defaultValue = DonanteForm.HUMANA) String tipo, Model model) {
        DonanteForm form = new DonanteForm();
        form.setTipo(DonanteForm.JURIDICA.equals(tipo) ? DonanteForm.JURIDICA : DonanteForm.HUMANA);
        prepararFormulario(model, form, null);
        return "admin/donantes/formulario";
    }

    @PostMapping("/admin/donantes/nuevo")
    public String crear(@ModelAttribute("form") DonanteForm form,
                        @RequestParam(required = false) String accion,
                        Model model,
                        RedirectAttributes redirect) {
        if (AGREGAR_REPRESENTANTE.equals(accion)) {
            form.getRepresentantes().add(new DonanteForm.RepresentanteForm());
            prepararFormulario(model, form, null);
            return "admin/donantes/formulario";
        }
        Map<String, String> errores = validar(form);
        if (!errores.isEmpty()) {
            prepararFormulario(model, form, null);
            model.addAttribute("errores", errores);
            AdminVista.avisar(model, "danger", "No se pudo dar de alta al donante.", "Revisá los campos marcados.");
            return "admin/donantes/formulario";
        }
        api.crearDonante(form);
        AdminVista.avisar(redirect, "success", "Donante dado de alta.",
                "Le enviamos a " + form.getCorreo() + " un correo de bienvenida para que defina su contraseña.");
        return "redirect:/admin/donantes";
    }

    // ------------------------------------------------------------ detalle

    @GetMapping("/admin/donantes/{id}")
    public String detalle(@PathVariable String id, Model model) {
        AdminVista.preparar(model, AdminVista.DONANTES);
        Donante donante = buscar(id);
        model.addAttribute("donante", donante);
        model.addAttribute("donacionesDonante", api.donacionesDeDonante(id));
        return "admin/donantes/detalle";
    }

    // ------------------------------------------------------------ edición

    @GetMapping("/admin/donantes/{id}/editar")
    public String editar(@PathVariable String id, Model model) {
        Donante donante = buscar(id);
        prepararFormulario(model, api.formularioDonante(id).orElseThrow(() -> noEncontrado("No se encontró el donante.")), donante);
        return "admin/donantes/formulario";
    }

    @PostMapping("/admin/donantes/{id}/editar")
    public String guardar(@PathVariable String id,
                          @ModelAttribute("form") DonanteForm form,
                          @RequestParam(required = false) String accion,
                          Model model,
                          RedirectAttributes redirect) {
        Donante donante = buscar(id);
        // El tipo de persona no se puede cambiar en la edición.
        form.setTipo(donante.juridica() ? DonanteForm.JURIDICA : DonanteForm.HUMANA);
        if (AGREGAR_REPRESENTANTE.equals(accion)) {
            form.getRepresentantes().add(new DonanteForm.RepresentanteForm());
            prepararFormulario(model, form, donante);
            return "admin/donantes/formulario";
        }
        Map<String, String> errores = validar(form);
        if (!errores.isEmpty()) {
            prepararFormulario(model, form, donante);
            model.addAttribute("errores", errores);
            AdminVista.avisar(model, "danger", "No se guardaron los cambios.", "Revisá los campos marcados.");
            return "admin/donantes/formulario";
        }
        api.modificarDonante(id, form);
        AdminVista.avisar(redirect, "success", "Cambios guardados.", "Los datos de " + donante.nombre() + " quedaron actualizados.");
        return "redirect:/admin/donantes/" + id;
    }

    // ------------------------------------------------------------ baja

    @GetMapping("/admin/donantes/{id}/baja")
    public String confirmarBaja(@PathVariable String id, Model model) {
        AdminVista.preparar(model, AdminVista.DONANTES);
        model.addAttribute("donante", buscar(id));
        return "admin/donantes/baja";
    }

    @PostMapping("/admin/donantes/{id}/baja")
    public String darDeBaja(@PathVariable String id, RedirectAttributes redirect) {
        Donante donante = buscar(id);
        api.darDeBajaDonante(id);
        AdminVista.avisar(redirect, "success", donante.nombre() + " fue dado de baja.",
                "Su historial de donaciones se conserva para la trazabilidad.");
        return "redirect:/admin/donantes";
    }

    // ------------------------------------------------------------ importación CSV (R20)

    @GetMapping("/admin/importar")
    public String importar(Model model) {
        AdminVista.preparar(model, AdminVista.DONANTES);
        return "admin/donantes/importar";
    }

    @PostMapping("/admin/importar")
    public String procesar(@RequestParam(name = "archivo", required = false) MultipartFile archivo,
                           Model model,
                           RedirectAttributes redirect) {
        String nombre = archivo == null ? null : archivo.getOriginalFilename();
        if (archivo == null || archivo.isEmpty() || nombre == null || !nombre.toLowerCase().endsWith(".csv")) {
            AdminVista.preparar(model, AdminVista.DONANTES);
            model.addAttribute("errores", Map.of("archivo", "Elegí un archivo .csv con los donantes a importar."));
            AdminVista.avisar(model, "danger", "No se procesó el archivo.", "Elegí un archivo con extensión .csv.");
            return "admin/donantes/importar";
        }
        AdminApi.ResumenImportacion resumen;
        try {
            resumen = api.importarDonantes(nombre, archivo.getBytes());
        } catch (java.io.IOException e) {
            AdminVista.preparar(model, AdminVista.DONANTES);
            AdminVista.avisar(model, "danger", "No se pudo leer el archivo.", "Probá de nuevo.");
            return "admin/donantes/importar";
        }
        redirect.addFlashAttribute("archivoProcesado", nombre);
        redirect.addFlashAttribute("resumenImportacion", resumen);
        AdminVista.avisar(redirect, "success", "Archivo procesado.",
                "Los donantes nuevos reciben un correo con su usuario para ingresar.");
        return "redirect:/admin/importar";
    }

    // ------------------------------------------------------------ utilidades

    private Donante buscar(String id) {
        return api.donante(id).orElseThrow(() -> noEncontrado("No se encontró el donante."));
    }

    private void prepararFormulario(Model model, DonanteForm form, Donante editado) {
        AdminVista.preparar(model, AdminVista.DONANTES);
        model.addAttribute("form", form);
        model.addAttribute("donanteEditado", editado);
        model.addAttribute("accionFormulario", editado == null ? "/admin/donantes/nuevo" : "/admin/donantes/" + editado.id() + "/editar");
        model.addAttribute("tabsTipo", List.of(
                new ItemTab(DonanteForm.HUMANA, "Persona humana", "user", "/admin/donantes/nuevo?tipo=humana"),
                new ItemTab(DonanteForm.JURIDICA, "Persona jurídica", "building", "/admin/donantes/nuevo?tipo=juridica")));
        model.addAttribute("opcionesTipoDocumento", AdminDatos.opcionesTipoDocumento());
        model.addAttribute("opcionesGenero", AdminDatos.opcionesGenero());
        model.addAttribute("opcionesTipoJuridico", AdminDatos.opcionesTipoJuridico());
        model.addAttribute("opcionesContacto", AdminDatos.opcionesContacto());
    }

    private Map<String, String> validar(DonanteForm f) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (f.esJuridica()) {
            requerido(errores, "razonSocial", f.getRazonSocial(), "Ingresá la razón social.");
            requerido(errores, "tipoJuridico", f.getTipoJuridico(), "Elegí el tipo de organización.");
            requerido(errores, "rubro", f.getRubro(), "Ingresá el rubro.");
            if (!tieneValor(f.getCuit()) || !f.getCuit().matches("\\d{2}-?\\d{8}-?\\d")) {
                errores.put("cuit", "Ingresá un CUIT válido, por ejemplo 30-12345678-9.");
            }
            for (int i = 0; i < f.getRepresentantes().size(); i++) {
                DonanteForm.RepresentanteForm r = f.getRepresentantes().get(i);
                if (!tieneValor(r.getNombre()) || !tieneValor(r.getDocumento())) {
                    errores.put("representante" + i, "Completá nombre y documento del representante.");
                }
            }
        } else {
            requerido(errores, "nombre", f.getNombre(), "Ingresá el nombre.");
            requerido(errores, "apellido", f.getApellido(), "Ingresá el apellido.");
            requerido(errores, "numeroDocumento", f.getNumeroDocumento(), "Ingresá el número de documento.");
        }
        requerido(errores, "calle", f.getCalle(), "Ingresá la calle.");
        requerido(errores, "altura", f.getAltura(), "Ingresá la altura.");
        requerido(errores, "ciudad", f.getCiudad(), "Ingresá la ciudad.");
        if (!tieneValor(f.getCorreo()) || !f.getCorreo().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            errores.put("correo", "Ingresá un correo válido: lo usamos para enviar el usuario.");
        }
        if ("WHATSAPP".equals(f.getContactoPredeterminado()) && !tieneValor(f.getWhatsapp())) {
            errores.put("whatsapp", "Para avisar por WhatsApp necesitamos el número.");
        }
        if ("SMS".equals(f.getContactoPredeterminado()) && !tieneValor(f.getTelefono())) {
            errores.put("telefono", "Para avisar por SMS necesitamos el teléfono.");
        }
        return errores;
    }

    private static void requerido(Map<String, String> errores, String campo, String valor, String mensaje) {
        if (!tieneValor(valor)) {
            errores.put(campo, mensaje);
        }
    }

}
