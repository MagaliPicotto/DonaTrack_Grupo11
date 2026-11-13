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

    private static final String AGREGAR_REPRESENTANTE = "agregar-representante";
    private static final Pattern CUIT = Pattern.compile("\\d{2}-?\\d{8}-?\\d");
    private static final Pattern CORREO = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    @GetMapping("/admin/entidades")
    public String listado(Model model) {
        AdminVista.preparar(model, AdminVista.ENTIDADES);
        model.addAttribute("entidades", AdminDatos.entidades());
        return "admin/entidades/lista";
    }

    // ------------------------------------------------------------ alta

    @GetMapping("/admin/entidades/nueva")
    public String nueva(Model model) {
        prepararFormulario(model, new EntidadForm(), null);
        return "admin/entidades/formulario";
    }

    @PostMapping("/admin/entidades/nueva")
    public String crear(@ModelAttribute("form") EntidadForm form,
                        @RequestParam(required = false) String accion,
                        Model model,
                        RedirectAttributes redirect) {
        if (AGREGAR_REPRESENTANTE.equals(accion)) {
            form.getRepresentantes().add(new RepresentanteForm());
            prepararFormulario(model, form, null);
            return "admin/entidades/formulario";
        }
        Map<String, String> errores = validar(form, null);
        if (!errores.isEmpty()) {
            prepararFormulario(model, form, null);
            model.addAttribute("errores", errores);
            AdminVista.avisar(model, "danger", "No se pudo dar de alta la entidad.", "Revisá los campos marcados.");
            return "admin/entidades/formulario";
        }
        AdminVista.avisar(redirect, "success", "Entidad dada de alta.",
                form.getRazonSocial() + " ya puede recibir donaciones. Le enviamos a " + form.getCorreo()
                        + " el usuario para ingresar.");
        return "redirect:/admin/entidades";
    }

    // ------------------------------------------------------------ detalle

    @GetMapping("/admin/entidades/{id}")
    public String detalle(@PathVariable String id, Model model) {
        AdminVista.preparar(model, AdminVista.ENTIDADES);
        model.addAttribute("entidad", buscar(id));
        return "admin/entidades/detalle";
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
                          @RequestParam(required = false) String accion,
                          Model model,
                          RedirectAttributes redirect) {
        Entidad entidad = buscar(id);
        if (AGREGAR_REPRESENTANTE.equals(accion)) {
            form.getRepresentantes().add(new RepresentanteForm());
            prepararFormulario(model, form, entidad);
            return "admin/entidades/formulario";
        }
        Map<String, String> errores = validar(form, entidad);
        if (!errores.isEmpty()) {
            prepararFormulario(model, form, entidad);
            model.addAttribute("errores", errores);
            AdminVista.avisar(model, "danger", "No se guardaron los cambios.", "Revisá los campos marcados.");
            return "admin/entidades/formulario";
        }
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
        AdminVista.avisar(redirect, "success", entidad.razonSocial() + " fue dada de baja.",
                "Sus necesidades dejan de recibir asignaciones; las donaciones recibidas siguen en el historial.");
        return "redirect:/admin/entidades";
    }

    // ------------------------------------------------------------ utilidades

    private Entidad buscar(String id) {
        return AdminDatos.entidad(id).orElseThrow(() -> noEncontrado("No se encontró la entidad."));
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
        } else if (AdminDatos.entidades().stream().anyMatch(e -> e.razonSocial().equalsIgnoreCase(f.getRazonSocial().trim())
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
        if (tieneValor(f.getCorreoAlternativo()) && !CORREO.matcher(f.getCorreoAlternativo().trim()).matches()) {
            errores.put("correoAlternativo", "El correo alternativo no tiene un formato válido.");
        }
        if (f.getRepresentantes().isEmpty()) {
            errores.put("representante0", "Cargá al menos un representante.");
        }
        for (int i = 0; i < f.getRepresentantes().size(); i++) {
            RepresentanteForm r = f.getRepresentantes().get(i);
            if (!tieneValor(r.getNombre()) || !tieneValor(r.getDocumento()) || !tieneValor(r.getCorreo())
                    || !CORREO.matcher(r.getCorreo().trim()).matches()) {
                errores.put("representante" + i, "Completá nombre, documento y un correo válido del representante.");
            }
        }
        return errores;
    }

}
