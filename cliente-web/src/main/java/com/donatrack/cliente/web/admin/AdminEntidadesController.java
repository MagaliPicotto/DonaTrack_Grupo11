package com.donatrack.cliente.web.admin;

import static com.donatrack.cliente.web.admin.AdminDonacionesController.noEncontrado;
import static com.donatrack.cliente.web.admin.AdminDonacionesController.tieneValor;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.donatrack.cliente.web.admin.AdminDatos.Entidad;
import com.donatrack.cliente.web.admin.DonanteForm.RepresentanteForm;

/**
 * Gestión de entidades beneficiarias: listado, alta, detalle, edición y baja (bocetos 49 y 50, R3).
 * No hay registro público: las entidades las da de alta la persona administradora.
 */
@Controller
public class AdminEntidadesController {

    private final AdminApi api;

    public AdminEntidadesController(AdminApi api) {
        this.api = api;
    }

    private static final Pattern CUIT = Pattern.compile("\\d{2}-?\\d{8}-?\\d");
    private static final Pattern CORREO = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    @GetMapping("/admin/entidades")
    public String listado(@RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int pagina,
                          @RequestParam(required = false) Integer tamanio,
                          @RequestParam(defaultValue = "activas") String estado,
                          @RequestParam(required = false) String orden,
                          @RequestParam(required = false) String direccion, Model model,
                          jakarta.servlet.http.HttpServletRequest pedido) {
        AdminVista.preparar(model, AdminVista.ENTIDADES);
        int porPagina = com.donatrack.cliente.web.Paginacion.tamanioValido(tamanio);
        com.donatrack.cliente.web.Ordenamiento ordenamiento = com.donatrack.cliente.web.Ordenamiento.de(orden, direccion, java.util.Set.of("nombre", "tipo", "ciudad"), pedido);
        String estadoValido = "bajas".equals(estado) ? "bajas" : "activas";
        AdminApi.Pagina<AdminDatos.Entidad> resultado = api.entidades(q, estadoValido,
                new AdminApi.Orden(ordenamiento.campo(), ordenamiento.direccion()), pagina, porPagina);
        model.addAttribute("ordenamiento", ordenamiento);
        model.addAttribute("estadoEntidades", estadoValido);
        String otro = "bajas".equals(estadoValido) ? "activas" : "bajas";
        long otras = api.entidades(q, otro, AdminApi.Orden.NINGUNO, 0, 1).totalElementos();
        long activas = "activas".equals(estadoValido) ? resultado.totalElementos() : otras;
        long bajas = "bajas".equals(estadoValido) ? resultado.totalElementos() : otras;
        model.addAttribute("pestanasEstado", java.util.List.of(
                com.donatrack.cliente.web.Pestanas.pestana(pedido, "estado", "activas", "Activas", activas, "building"),
                com.donatrack.cliente.web.Pestanas.pestana(pedido, "estado", "bajas", "Dadas de baja", bajas, "trash")));
        model.addAttribute("entidades", resultado.contenido());
        model.addAttribute("totalEntidades", resultado.totalElementos());
        model.addAttribute("paginacion", com.donatrack.cliente.web.Paginacion.de(pagina, resultado.totalPaginas(),
                resultado.totalElementos(), porPagina, pedido));
        model.addAttribute("busqueda", q);
        return "admin/entidades/lista";
    }

    // ------------------------------------------------------------ reactivación

    @PostMapping("/admin/entidades/{id}/reactivar")
    public String reactivar(@PathVariable String id, RedirectAttributes redirect) {
        AdminDatos.Entidad entidad = api.entidad(id).orElseThrow(() -> noEncontrado("No se encontró la entidad."));
        api.reactivarEntidad(id);
        AdminVista.avisar(redirect, "success", entidad.razonSocial() + " volvió a estar activa.",
                "Sus necesidades vuelven a participar de la asignación y puede iniciar sesión con su cuenta.");
        return "redirect:/admin/entidades/" + id;
    }

    // ------------------------------------------------------------ detalle

    @GetMapping("/admin/entidades/{id}")
    public String detalle(@PathVariable String id, Model model) {
        AdminVista.preparar(model, AdminVista.ENTIDADES);
        model.addAttribute("entidad", buscar(id));
        return "admin/entidades/detalle";
    }

    // ------------------------------------------------------------ alta

    @GetMapping("/admin/entidades/nueva")
    public String nueva(Model model) {
        prepararFormulario(model, new EntidadForm(), null);
        return "admin/entidades/formulario";
    }

    /** Alta por el admin: donaciones crea la entidad y le pide el usuario a autenticación (le llega por mail). */
    @PostMapping("/admin/entidades/nueva")
    public String crear(@ModelAttribute("form") EntidadForm form, Model model, RedirectAttributes redirect) {
        Map<String, String> errores = validar(form, null);
        if (!errores.isEmpty()) {
            prepararFormulario(model, form, null);
            model.addAttribute("errores", errores);
            AdminVista.avisar(model, "danger", "No se pudo dar de alta la entidad.", "Revisá los campos marcados.");
            return "admin/entidades/formulario";
        }
        api.crearEntidad(form);
        AdminVista.avisar(redirect, "success", form.getRazonSocial() + " quedó registrada.",
                "Le enviamos a " + form.getCorreo().trim() + " el usuario y una contraseña temporal para ingresar.");
        return "redirect:/admin/entidades";
    }

    // ------------------------------------------------------------ edición

    @GetMapping("/admin/entidades/{id}/editar")
    public String editar(@PathVariable String id, Model model) {
        Entidad entidad = buscar(id);
        prepararFormulario(model, EntidadForm.desde(entidad), entidad);
        return "admin/entidades/formulario";
    }

    @PostMapping("/admin/entidades/{id}/editar")
    public String guardar(@PathVariable String id,
                          @ModelAttribute("form") EntidadForm form,
                          Model model,
                          RedirectAttributes redirect) {
        Entidad entidad = buscar(id);
        Map<String, String> errores = validar(form, entidad);
        if (!errores.isEmpty()) {
            prepararFormulario(model, form, entidad);
            model.addAttribute("errores", errores);
            AdminVista.avisar(model, "danger", "No se guardaron los cambios.", "Revisá los campos marcados.");
            return "admin/entidades/formulario";
        }
        api.modificarEntidad(id, form);
        AdminVista.avisar(redirect, "success", "Cambios guardados.", "Los datos de " + form.getRazonSocial() + " quedaron actualizados.");
        return "redirect:/admin/entidades/" + id;
    }

    // ------------------------------------------------------------ baja

    @GetMapping("/admin/entidades/{id}/baja")
    public String confirmarBaja(@PathVariable String id, Model model) {
        AdminVista.preparar(model, AdminVista.ENTIDADES);
        model.addAttribute("entidad", buscar(id));
        return "admin/entidades/baja";
    }

    @PostMapping("/admin/entidades/{id}/baja")
    public String darDeBaja(@PathVariable String id, RedirectAttributes redirect) {
        Entidad entidad = buscar(id);
        api.darDeBajaEntidad(id);
        AdminVista.avisar(redirect, "success", entidad.razonSocial() + " fue dada de baja.",
                "Sus necesidades dejan de recibir asignaciones; las donaciones recibidas siguen en el historial.");
        return "redirect:/admin/entidades";
    }

    // ------------------------------------------------------------ utilidades

    private Entidad buscar(String id) {
        return api.entidad(id).orElseThrow(() -> noEncontrado("No se encontró la entidad."));
    }

    private void prepararFormulario(Model model, EntidadForm form, Entidad editada) {
        AdminVista.preparar(model, AdminVista.ENTIDADES);
        model.addAttribute("form", form);
        model.addAttribute("entidadEditada", editada);
        model.addAttribute("accionFormulario", editada == null ? "/admin/entidades/nueva" : "/admin/entidades/" + editada.id() + "/editar");
        model.addAttribute("opcionesTipoJuridico", AdminDatos.opcionesTipoJuridico());
    }

    /** Campos obligatorios, formato de CUIT y correos, representantes completos y nombre no repetido. */
    private Map<String, String> validar(EntidadForm f, Entidad editada) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (!tieneValor(f.getRazonSocial())) {
            errores.put("razonSocial", "Ingresá la razón social.");
        } else if (api.entidades().stream().anyMatch(e -> e.razonSocial().equalsIgnoreCase(f.getRazonSocial().trim())
                && (editada == null || !e.id().equals(editada.id())))) {
            errores.put("razonSocial", "Ya hay una entidad con ese nombre.");
        }
        if (!tieneValor(f.getCuit()) || !CUIT.matcher(f.getCuit().trim()).matches()) {
            errores.put("cuit", "Ingresá un CUIT válido, por ejemplo 30-12345678-9.");
        }
        if (!tieneValor(f.getTipoJuridico())) {
            errores.put("tipoJuridico", "Elegí el tipo de organización.");
        }
        if (!tieneValor(f.getRubro())) {
            errores.put("rubro", "Contá qué tipo de entidad es, por ejemplo Comedor infantil.");
        }
        if (!tieneValor(f.getCalle())) {
            errores.put("calle", "Ingresá la dirección.");
        }
        if (!tieneValor(f.getLocalidad())) {
            errores.put("localidad", "Ingresá la localidad o barrio.");
        }
        if (!tieneValor(f.getTelefono())) {
            errores.put("telefono", "Ingresá un teléfono de contacto.");
        }
        if (!tieneValor(f.getCorreo()) || !CORREO.matcher(f.getCorreo().trim()).matches()) {
            errores.put("correo", "Ingresá un correo institucional válido: lo usamos para enviar el usuario.");
        }
        return errores;
    }

}
