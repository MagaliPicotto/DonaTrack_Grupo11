package com.donatrack.cliente.web.entidad;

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

import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.ui.Ui.EnlaceNav;
import com.donatrack.cliente.web.Avisos;
import com.donatrack.cliente.web.NavegacionAreas;
import com.donatrack.cliente.web.entidad.EntidadApi.Necesidad;

/**
 * Acciones sobre las necesidades de la entidad (R10): alta recurrente (con frecuencia) o extraordinaria (con la
 * situación que la origina), edición, baja lógica y reactivación, contra /necesidades de donaciones.
 */
@Controller
public class EntidadNecesidadesController {

    private static final String LISTADO = "redirect:/entidad/necesidades";
    private static final String NUEVA = "redirect:/entidad/necesidades/nueva";

    private final EntidadApi api;

    public EntidadNecesidadesController(EntidadApi api) {
        this.api = api;
    }

    /** Página propia para cargar una necesidad (antes era un formulario al pie del listado). */
    @GetMapping("/entidad/necesidades/nueva")
    public String nueva(Model model) {
        model.addAttribute("navEnlaces", NavegacionAreas.pestanasEntidad("necesidades"));
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/entidad", false),
                new EnlaceNav("Mis necesidades", "/entidad/necesidades", false),
                new EnlaceNav("Nueva necesidad", "/entidad/necesidades/nueva", true)));
        model.addAttribute("tiposNecesidad", List.of(
                new com.donatrack.cliente.ui.Ui.Opcion("RECURRENTE", "Recurrente"),
                new com.donatrack.cliente.ui.Ui.Opcion("EXTRAORDINARIA", "Extraordinaria")));
        model.addAttribute("subcategorias", api.subcategorias());
        model.addAttribute("unidadesSubcategorias", api.unidadesSubcategoriasJson());
        model.addAttribute("periodos", EntidadApi.opcionesPeriodo());
        return "entidad/necesidad-nueva";
    }

    @PostMapping("/entidad/necesidades")
    public String crear(@RequestParam Map<String, String> datos, RedirectAttributes redirect) {
        Map<String, String> errores = validar(datos, true);
        if (!errores.isEmpty()) {
            Avisos.avisar(redirect, "danger", "No se registró la necesidad.", String.join(" ", errores.values()));
            return NUEVA;
        }
        String descripcion = datos.get("descripcion").trim();
        try {
            if ("RECURRENTE".equals(datos.get("tipo"))) {
                api.crearRecurrente(datos.get("subcategoria"), descripcion, cantidad(datos), datos.get("periodo"));
            } else {
                api.crearExtraordinaria(datos.get("subcategoria"), descripcion, cantidad(datos), datos.get("situacion").trim());
            }
        } catch (ConexionException e) {
            Avisos.avisar(redirect, "danger", "No se registró la necesidad.", e.getMessage());
            return NUEVA;
        }
        Avisos.avisar(redirect, "success", "Necesidad «" + descripcion + "» registrada.",
                "Ya se considera en las próximas asignaciones.");
        return LISTADO;
    }

    @GetMapping("/entidad/necesidades/{codigo}/editar")
    public String editar(@PathVariable String codigo, Model model) {
        Necesidad necesidad = api.necesidad(codigo);
        model.addAttribute("navEnlaces", NavegacionAreas.pestanasEntidad("necesidades"));
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/entidad", false),
                new EnlaceNav("Mis necesidades", "/entidad/necesidades", false),
                new EnlaceNav("Editar necesidad", "/entidad/necesidades/" + codigo + "/editar", true)));
        model.addAttribute("necesidad", necesidad);
        model.addAttribute("recurrente", necesidad.recurrente());
        model.addAttribute("periodos", EntidadApi.opcionesPeriodo());
        return "entidad/necesidad-editar";
    }

    @PostMapping("/entidad/necesidades/{codigo}/editar")
    public String guardar(@PathVariable String codigo, @RequestParam Map<String, String> datos,
                          RedirectAttributes redirect) {
        Necesidad necesidad = api.necesidad(codigo);
        datos.put("tipo", necesidad.recurrente() ? "RECURRENTE" : "EXTRAORDINARIA");
        Map<String, String> errores = validar(datos, false);
        if (!errores.isEmpty()) {
            Avisos.avisar(redirect, "danger", "No se guardaron los cambios.", String.join(" ", errores.values()));
            return "redirect:/entidad/necesidades/" + codigo + "/editar";
        }
        String descripcion = datos.get("descripcion").trim();
        try {
            api.modificar(necesidad, descripcion, cantidad(datos), datos.get("periodo"));
        } catch (ConexionException e) {
            Avisos.avisar(redirect, "danger", "No se guardaron los cambios.", e.getMessage());
            return "redirect:/entidad/necesidades/" + codigo + "/editar";
        }
        Avisos.avisar(redirect, "success", "Cambios guardados.", "«" + descripcion + "» quedó actualizada.");
        return LISTADO;
    }

    @PostMapping("/entidad/necesidades/{codigo}/baja")
    public String darDeBaja(@PathVariable String codigo, RedirectAttributes redirect) {
        Necesidad necesidad = api.necesidad(codigo);
        try {
            api.darDeBaja(necesidad);
        } catch (ConexionException e) {
            Avisos.avisar(redirect, "danger", "No se dio de baja la necesidad.", e.getMessage());
            return LISTADO;
        }
        Avisos.avisar(redirect, "success", "«" + necesidad.descripcion() + "» pasó a necesidades inactivas.",
                "Podés reactivarla cuando la vuelvas a necesitar.");
        return LISTADO;
    }

    @PostMapping("/entidad/necesidades/{codigo}/reactivar")
    public String reactivar(@PathVariable String codigo, RedirectAttributes redirect) {
        Necesidad necesidad = api.necesidad(codigo);
        try {
            api.reactivar(necesidad);
        } catch (ConexionException e) {
            Avisos.avisar(redirect, "danger", "No se reactivó la necesidad.", e.getMessage());
            return LISTADO;
        }
        Avisos.avisar(redirect, "success", "«" + necesidad.descripcion() + "» volvió a estar vigente.", null);
        return LISTADO;
    }

    // ------------------------------------------------------------ utilidades

    /** Valida los campos; la frecuencia o la situación dependen del tipo. */
    private static Map<String, String> validar(Map<String, String> d, boolean alta) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (vacio(d.get("descripcion"))) {
            errores.put("descripcion", "Contá para qué se necesita.");
        }
        if (alta && vacio(d.get("subcategoria"))) {
            errores.put("subcategoria", "Elegí la subcategoría.");
        }
        try {
            if (cantidad(d) <= 0) {
                errores.put("cantidad", "La cantidad tiene que ser mayor a cero.");
            }
        } catch (NumberFormatException e) {
            errores.put("cantidad", "Ingresá la cantidad en números.");
        }
        if ("RECURRENTE".equals(d.get("tipo"))) {
            if (vacio(d.get("periodo"))) {
                errores.put("periodo", "Las necesidades recurrentes llevan frecuencia.");
            }
        } else if ("EXTRAORDINARIA".equals(d.get("tipo"))) {
            if (alta && vacio(d.get("situacion"))) {
                errores.put("situacion", "Contá qué situación origina la necesidad extraordinaria.");
            }
        } else {
            errores.put("tipo", "Elegí si es recurrente o extraordinaria.");
        }
        return errores;
    }

    private static float cantidad(Map<String, String> d) {
        return Float.parseFloat(d.getOrDefault("cantidad", "").trim().replace(',', '.'));
    }

    private static boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

}
