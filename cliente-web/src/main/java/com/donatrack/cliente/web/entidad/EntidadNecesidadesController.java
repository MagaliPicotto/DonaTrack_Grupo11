package com.donatrack.cliente.web.entidad;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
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

import com.donatrack.cliente.ui.Ui.EnlaceNav;
import com.donatrack.cliente.ui.Ui.Opcion;
import com.donatrack.cliente.web.Avisos;
import com.donatrack.cliente.web.NavegacionAreas;
import com.donatrack.cliente.web.entidad.EntidadController.NecesidadMock;

import jakarta.servlet.http.HttpSession;

/**
 * Acciones sobre las necesidades de la entidad (bocetos 23 a 26, R10): alta recurrente o extraordinaria,
 * edición según el tipo, baja lógica con confirmación y reactivación. El estado vive en {@link NecesidadesDemo}.
 */
@Controller
public class EntidadNecesidadesController {

    private static final String LISTADO = "redirect:/entidad/necesidades";
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @PostMapping("/entidad/necesidades")
    public String crear(@RequestParam Map<String, String> datos, HttpSession sesion, RedirectAttributes redirect) {
        Map<String, String> errores = validar(datos, true);
        if (!errores.isEmpty()) {
            Avisos.avisar(redirect, "danger", "No se registró la necesidad.", String.join(" ", errores.values()));
            return LISTADO + "#nueva-necesidad";
        }
        boolean recurrente = "RECURRENTE".equals(datos.get("tipo"));
        NecesidadMock nueva = NecesidadesDemo.de(sesion).agregar(datos.get("descripcion").trim(), datos.get("subcategoria"),
                unidad(datos), cantidad(datos), recurrente ? "Recurrente" : "Extraordinaria", periodo(datos, recurrente));
        Avisos.avisar(redirect, "success", "Necesidad «" + nueva.descripcion() + "» registrada.",
                "Ya se considera en las próximas asignaciones.");
        return LISTADO;
    }

    @GetMapping("/entidad/necesidades/{codigo}/editar")
    public String editar(@PathVariable String codigo, Model model, HttpSession sesion) {
        NecesidadMock necesidad = buscar(sesion, codigo);
        boolean recurrente = "Recurrente".equals(necesidad.tipo());
        model.addAttribute("navEnlaces", NavegacionAreas.pestanasEntidad("necesidades"));
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/entidad", false),
                new EnlaceNav("Mis necesidades", "/entidad/necesidades", false),
                new EnlaceNav("Editar necesidad", "/entidad/necesidades/" + codigo + "/editar", true)));
        model.addAttribute("necesidad", necesidad);
        model.addAttribute("recurrente", recurrente);
        model.addAttribute("fechaLimite", recurrente ? null : fechaIso(necesidad.periodo()));
        model.addAttribute("periodos", periodos());
        return "entidad/necesidad-editar";
    }

    @PostMapping("/entidad/necesidades/{codigo}/editar")
    public String guardar(@PathVariable String codigo, @RequestParam Map<String, String> datos,
                          HttpSession sesion, RedirectAttributes redirect) {
        NecesidadMock necesidad = buscar(sesion, codigo);
        boolean recurrente = "Recurrente".equals(necesidad.tipo());
        datos.put("tipo", recurrente ? "RECURRENTE" : "EXTRAORDINARIA");
        Map<String, String> errores = validar(datos, false);
        if (!errores.isEmpty()) {
            Avisos.avisar(redirect, "danger", "No se guardaron los cambios.", String.join(" ", errores.values()));
            return "redirect:/entidad/necesidades/" + codigo + "/editar";
        }
        NecesidadesDemo.de(sesion).reemplazar(codigo, datos.get("descripcion").trim(), necesidad.subcategoria(),
                unidad(datos), cantidad(datos), periodo(datos, recurrente));
        Avisos.avisar(redirect, "success", "Cambios guardados.", "«" + datos.get("descripcion").trim() + "» quedó actualizada.");
        return LISTADO;
    }

    @PostMapping("/entidad/necesidades/{codigo}/baja")
    public String darDeBaja(@PathVariable String codigo, HttpSession sesion, RedirectAttributes redirect) {
        NecesidadMock necesidad = NecesidadesDemo.de(sesion).darDeBaja(codigo).orElseThrow(EntidadNecesidadesController::noEncontrada);
        Avisos.avisar(redirect, "success", "«" + necesidad.descripcion() + "» pasó a necesidades inactivas.",
                "Podés reactivarla cuando la vuelvas a necesitar.");
        return LISTADO;
    }

    @PostMapping("/entidad/necesidades/{codigo}/reactivar")
    public String reactivar(@PathVariable String codigo, HttpSession sesion, RedirectAttributes redirect) {
        NecesidadMock necesidad = NecesidadesDemo.de(sesion).reactivar(codigo).orElseThrow(EntidadNecesidadesController::noEncontrada);
        Avisos.avisar(redirect, "success", "«" + necesidad.descripcion() + "» volvió a estar vigente.", null);
        return LISTADO;
    }

    // ------------------------------------------------------------ utilidades

    static List<Opcion> periodos() {
        return List.of(new Opcion("Semanal", "Semanal"), new Opcion("Quincenal", "Quincenal"),
                new Opcion("Mensual", "Mensual"), new Opcion("Trimestral", "Trimestral"));
    }

    private static NecesidadMock buscar(HttpSession sesion, String codigo) {
        return NecesidadesDemo.de(sesion).buscar(codigo).orElseThrow(EntidadNecesidadesController::noEncontrada);
    }

    private static ResponseStatusException noEncontrada() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la necesidad.");
    }

    /** Valida los campos; la frecuencia o la fecha límite dependen del tipo (boceto 24). */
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
            try {
                if (LocalDate.parse(d.getOrDefault("fechaLimite", "")).isBefore(LocalDate.now())) {
                    errores.put("fechaLimite", "La fecha límite no puede haber pasado.");
                }
            } catch (DateTimeParseException e) {
                errores.put("fechaLimite", "Las necesidades extraordinarias llevan fecha límite.");
            }
        } else {
            errores.put("tipo", "Elegí si es recurrente o extraordinaria.");
        }
        return errores;
    }

    private static int cantidad(Map<String, String> d) {
        return Integer.parseInt(d.getOrDefault("cantidad", "").trim());
    }

    private static String unidad(Map<String, String> d) {
        return vacio(d.get("unidad")) ? "unidades" : d.get("unidad").trim();
    }

    private static String periodo(Map<String, String> d, boolean recurrente) {
        return recurrente ? d.get("periodo") : "Hasta " + LocalDate.parse(d.get("fechaLimite")).format(FECHA);
    }

    private static String fechaIso(String periodo) {
        try {
            return LocalDate.parse(periodo.replace("Hasta ", ""), FECHA).toString();
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

}
