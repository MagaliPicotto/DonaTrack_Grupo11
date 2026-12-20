package com.donatrack.cliente.web.entidad;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.ui.Ui.EnlaceNav;
import com.donatrack.cliente.web.Avisos;
import com.donatrack.cliente.web.DatosEntrega;
import com.donatrack.cliente.web.NavegacionAreas;
import com.donatrack.cliente.web.entidad.EntidadApi.DonacionAsignada;
import com.donatrack.cliente.web.entidad.EntidadApi.Evento;
import com.donatrack.cliente.web.entidad.EntidadApi.Seguimiento;

/**
 * Donaciones asignadas a la entidad: detalle con historial (R11), confirmación de recepción con foto (R12) y
 * entrega no recibida. La recepción y la no recepción las registra donaciones, que avisa a logística y al donante.
 */
@Controller
public class EntidadDonacionesController {

    private static final List<String> RECORRIDO = List.of("asignada", "lista", "transito");
    /** Estados con camión: lista para entrega (ruta sin salir), en traslado, entregada o fallida. */
    private static final List<String> CON_CAMION = List.of("lista", "transito", "entregada", "fallida");

    private final EntidadApi api;

    /** Base pública de donaciones: las fotos de los bienes se ven en {base}/fotos/bienes/{nombre}. */
    @Value("${app.donaciones.public-url}")
    private String urlPublicaDonaciones;

    public EntidadDonacionesController(EntidadApi api) {
        this.api = api;
    }

    @GetMapping("/entidad/donaciones/{codigo}")
    public String detalle(@PathVariable String codigo, Model model) {
        EntidadApi.Detalle detalle = api.detalle(codigo);
        DonacionAsignada donacion = detalle.donacion();
        List<Evento> historial = detalle.historial();
        model.addAttribute("navEnlaces", NavegacionAreas.pestanasEntidad("donaciones"));
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/entidad", false),
                new EnlaceNav("Donaciones asignadas", "/entidad/donaciones", false),
                new EnlaceNav(donacion.nombre(), "/entidad/donaciones/" + donacion.codigo(), true)));
        model.addAttribute("donacion", donacion);
        model.addAttribute("entrega", entrega(donacion, historial));
        model.addAttribute("datosEntrega", datosEntrega(donacion, historial));
        model.addAttribute("bienes", api.bienes(donacion));
        model.addAttribute("urlFotosBienes", urlPublicaDonaciones + "/fotos/bienes/");
        model.addAttribute("sinPaso", api.sinPasoDelCamion(List.of(donacion)));
        model.addAttribute("pasos", pasos(donacion));
        model.addAttribute("historial", historial);
        return "entidad/donacion-detalle";
    }

    @PostMapping("/entidad/donaciones/{codigo}/recepcion")
    public String confirmarRecepcion(@PathVariable String codigo,
                                     @RequestParam(name = "archivo", required = false) MultipartFile foto,
                                     RedirectAttributes redirect) {
        if (foto == null || foto.isEmpty()) {
            Avisos.avisar(redirect, "danger", "Falta la foto de recepción.", "Adjuntá una foto de los bienes recibidos para confirmar.");
            return "redirect:/entidad/donaciones/" + codigo + "/recepcion";
        }
        DonacionAsignada donacion = api.donacion(codigo);
        try {
            api.confirmarRecepcion(donacion, foto);
        } catch (IOException e) {
            Avisos.avisar(redirect, "danger", "No se pudo leer la foto.", "Probá de nuevo.");
            return "redirect:/entidad/donaciones/" + codigo + "/recepcion";
        } catch (ConexionException e) {
            Avisos.avisar(redirect, "danger", "No se confirmó la recepción.", e.getMessage());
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
        if (justificacion == null || justificacion.isBlank()) {
            Avisos.avisar(redirect, "danger", "Falta la justificación.", "Contanos qué pasó con la entrega.");
            return "redirect:/entidad/donaciones/" + codigo + "/recepcion?modo=no-recibida";
        }
        DonacionAsignada donacion = api.donacion(codigo);
        try {
            api.informarNoRecibida(donacion, justificacion.trim());
        } catch (ConexionException e) {
            Avisos.avisar(redirect, "danger", "No se registró la entrega no recibida.", e.getMessage());
            return "redirect:/entidad/donaciones/" + codigo + "/recepcion?modo=no-recibida";
        }
        Avisos.avisar(redirect, "warning", donacion.codigo() + ": registramos que no fue recibida.",
                "El equipo revisará el caso y te avisamos cómo sigue.");
        redirect.addFlashAttribute("noRecibida", donacion.codigo());
        return "redirect:/entidad/donaciones";
    }

    // ------------------------------------------------------------ armado del detalle

    /**
     * Camión, entrega prevista, dirección (la de logística o la de la entidad) y cómo va el recorrido; en traslado,
     * también la última señal. Entregada o fallida sin datos de logística: el camión del historial ("Camión AB123CD").
     */
    private DatosEntrega datosEntrega(DonacionAsignada d, List<Evento> historial) {
        if (!CON_CAMION.contains(d.estado())) {
            return null;
        }
        String camionHistorial = historial.stream().map(Evento::detalle)
                .filter(x -> x != null && x.startsWith("Camión ")).map(x -> x.substring(7)).reduce((a, b) -> b)
                .orElse(null);
        DatosEntrega datos = api.datosEntrega(d);
        if (datos == null) {
            if (camionHistorial == null) {
                return null;
            }
            datos = DatosEntrega.soloCamion(camionHistorial);
        }
        if (datos.camion() == null && camionHistorial != null) {
            datos = datos.conCamion(camionHistorial);
        }
        if (datos.direccion() == null) {
            datos = datos.conDireccion(api.datosEntidad().direccion());
        }
        if ("transito".equals(d.estado())) {
            List<Seguimiento> seguimientos = api.seguimientos(List.of(d));
            if (!seguimientos.isEmpty() && seguimientos.get(0).enCamino()) {
                datos = datos.conUltimaSenal(seguimientos.get(0).ultimaActualizacion());
            }
        }
        return datos;
    }

    private Entrega entrega(DonacionAsignada d, List<Evento> historial) {
        boolean entregada = "entregada".equals(d.estado());
        boolean fallida = "fallida".equals(d.estado());
        String justificacion = fallida
                ? historial.stream().filter(e -> "Entrega fallida".equals(e.estado())).map(Evento::detalle)
                        .reduce((a, b) -> b).orElse(null)
                : null;
        return new Entrega(d.fecha(), d.condicion(),
                entregada ? api.urlFoto(d) : null,
                entregada ? "La entidad confirmó la recepción" + (d.fotoRecepcion() != null ? " con una foto como constancia." : ".") : null,
                justificacion);
    }

    /** Recorrido de estados para la línea de tiempo (completados hasta el estado actual). */
    private static List<Paso> pasos(DonacionAsignada d) {
        List<String> nombres = new ArrayList<>(List.of("Asignada", "Lista para entrega", "En tránsito"));
        nombres.add("fallida".equals(d.estado()) ? "Entrega fallida" : "Entregada");
        int actual = RECORRIDO.contains(d.estado()) ? RECORRIDO.indexOf(d.estado()) : 3;
        List<Paso> pasos = new ArrayList<>();
        for (int i = 0; i < nombres.size(); i++) {
            pasos.add(new Paso(nombres.get(i), i <= actual, i == actual));
        }
        return pasos;
    }

    /** asignada: fecha de asignación (el donante no se muestra: la entidad no tiene acceso a sus datos). */
    public record Entrega(String asignada, String condicion, String foto, String comprobante, String justificacion) {
    }

    public record Paso(String nombre, boolean completo, boolean actual) {
    }
}
