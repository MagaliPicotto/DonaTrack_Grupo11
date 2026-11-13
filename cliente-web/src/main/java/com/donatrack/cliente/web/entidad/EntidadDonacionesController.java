package com.donatrack.cliente.web.entidad;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.donatrack.cliente.ui.Ui.EnlaceNav;
import com.donatrack.cliente.web.Avisos;
import com.donatrack.cliente.web.NavegacionAreas;
import com.donatrack.cliente.web.entidad.EntidadController.DonacionEntidadMock;

/**
 * Donaciones asignadas a la entidad: detalle con historial (boceto 29), confirmación de recepción con foto
 * (boceto 31, R12) y registro de entrega no recibida (boceto 32). Las acciones no guardan nada: avisan el resultado.
 */
@Controller
public class EntidadDonacionesController {

    @GetMapping("/entidad/donaciones/{codigo}")
    public String detalle(@PathVariable String codigo, Model model) {
        DonacionEntidadMock donacion = buscar(codigo);
        model.addAttribute("navEnlaces", NavegacionAreas.pestanasEntidad("donaciones"));
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/entidad", false),
                new EnlaceNav("Donaciones asignadas", "/entidad/donaciones", false),
                new EnlaceNav(donacion.codigo(), "/entidad/donaciones/" + donacion.codigo(), true)));
        model.addAttribute("donacion", donacion);
        model.addAttribute("entrega", entrega(donacion));
        model.addAttribute("pasos", pasos(donacion));
        model.addAttribute("historial", historial(donacion));
        return "entidad/donacion-detalle";
    }

    @PostMapping("/entidad/donaciones/{codigo}/recepcion")
    public String confirmarRecepcion(@PathVariable String codigo,
                                     @RequestParam(name = "archivo", required = false) MultipartFile foto,
                                     RedirectAttributes redirect) {
        DonacionEntidadMock donacion = buscar(codigo);
        if (foto == null || foto.isEmpty()) {
            Avisos.avisar(redirect, "danger", "Falta la foto de recepción.", "Adjuntá una foto de los bienes recibidos para confirmar.");
            return "redirect:/entidad/donaciones/" + codigo + "/recepcion";
        }
        Avisos.avisar(redirect, "success", "Recepción de " + donacion.codigo() + " confirmada.",
                "Avisamos al donante y la foto queda como comprobante de la entrega.");
        return "redirect:/entidad/donaciones";
    }

    @PostMapping("/entidad/donaciones/{codigo}/no-recibida")
    public String informarNoRecibida(@PathVariable String codigo,
                                     @RequestParam(required = false) String justificacion,
                                     RedirectAttributes redirect) {
        DonacionEntidadMock donacion = buscar(codigo);
        if (justificacion == null || justificacion.isBlank()) {
            Avisos.avisar(redirect, "danger", "Falta la justificación.", "Contanos qué pasó con la entrega.");
            return "redirect:/entidad/donaciones/" + codigo + "/recepcion?modo=no-recibida";
        }
        Avisos.avisar(redirect, "warning", donacion.codigo() + ": registramos que no fue recibida.",
                "El equipo revisará el caso y te avisamos cómo sigue.");
        redirect.addFlashAttribute("noRecibida", donacion.codigo());
        return "redirect:/entidad/donaciones";
    }

    // ------------------------------------------------------------ datos de muestra del detalle

    private static DonacionEntidadMock buscar(String codigo) {
        return EntidadController.DONACIONES.stream().filter(d -> d.codigo().equals(codigo)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la donación."));
    }

    private static Entrega entrega(DonacionEntidadMock d) {
        boolean entregada = "entregada".equals(d.estado());
        boolean fallida = "fallida".equals(d.estado());
        String camion = "asignada".equals(d.estado()) ? null : "AB 123 CD · Iveco Daily 55";
        return new Entrega("Ana Pérez", "Usado", camion, "Ruta 6 km 82, Zárate",
                entregada || fallida ? null : "Hace 2 min",
                entregada ? "/img/publico/sillas.svg" : null,
                entregada ? "El 26/10/2026, con la foto recepcion-" + d.codigo() + ".jpg como constancia." : null,
                fallida ? "El camión llegó fuera del horario acordado y la escuela estaba cerrada." : null);
    }

    /** Recorrido de estados para la línea de tiempo (completados hasta el estado actual). */
    private static List<Paso> pasos(DonacionEntidadMock d) {
        List<String> nombres = new ArrayList<>(List.of("En depósito", "Asignada", "Lista para entregar", "En traslado"));
        nombres.add("fallida".equals(d.estado()) ? "Entrega fallida" : "Entregada");
        int actual = switch (d.estado()) {
            case "asignada" -> 1;
            case "lista" -> 2;
            case "transito" -> 3;
            default -> 4;
        };
        List<Paso> pasos = new ArrayList<>();
        for (int i = 0; i < nombres.size(); i++) {
            pasos.add(new Paso(nombres.get(i), i <= actual, i == actual));
        }
        return pasos;
    }

    private static List<Evento> historial(DonacionEntidadMock d) {
        List<Evento> eventos = new ArrayList<>(List.of(
                new Evento("2026-10-20", "En depósito", "Donación registrada y recibida en el depósito."),
                new Evento("2026-10-22", "Asignada", "Asignada a tu entidad.")));
        if (List.of("lista", "transito", "entregada", "fallida").contains(d.estado())) {
            eventos.add(new Evento("2026-10-24", "Lista para entregar", "Mercadería preparada y camión asignado."));
        }
        if (List.of("transito", "entregada", "fallida").contains(d.estado())) {
            eventos.add(new Evento("2026-10-25", "En traslado", "Camión AB 123 CD en camino a la entidad."));
        }
        if ("entregada".equals(d.estado())) {
            eventos.add(new Evento("2026-10-26", "Entregada", "Recepción confirmada por la entidad con fotografía."));
        }
        if ("fallida".equals(d.estado())) {
            eventos.add(new Evento("2026-10-26", "Entrega fallida", "La entidad informó que no recibió la donación."));
            eventos.add(new Evento("2026-10-27", "Revisión administrativa", "El equipo revisa el caso y define la devolución al depósito."));
        }
        return eventos;
    }

    public record Entrega(String donante, String condicion, String camion, String direccion, String ultimaSenal,
                          String foto, String comprobante, String justificacion) {
    }

    public record Paso(String nombre, boolean completo, boolean actual) {
    }

    public record Evento(String fecha, String estado, String detalle) {
    }

}
