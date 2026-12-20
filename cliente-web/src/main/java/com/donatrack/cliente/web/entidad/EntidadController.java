package com.donatrack.cliente.web.entidad;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import com.donatrack.cliente.ui.Ui.EnlaceNav;
import com.donatrack.cliente.ui.Ui.ItemTab;
import com.donatrack.cliente.web.NavegacionAreas;
import com.donatrack.cliente.web.entidad.EntidadApi.DonacionAsignada;
import com.donatrack.cliente.web.entidad.EntidadApi.Necesidad;
import com.donatrack.cliente.web.entidad.EntidadApi.Periodo;

/**
 * Pantallas de la entidad beneficiaria: necesidades (R10), donaciones asignadas (R11), confirmación de recepción
 * (R12) y seguimiento en el mapa de las entregas en camino (R14). Los datos salen de {@link EntidadApi}.
 */
@Controller
@RequestMapping("/entidad")
public class EntidadController {

    /** Necesidades por página en «Mis necesidades». */
    static final int TAMANIO_NECESIDADES = 10;

    /** Estados de las donaciones que todavía no salieron hacia la entidad («Próximas entregas»). */
    private static final java.util.Set<String> PROXIMAS = java.util.Set.of("asignada", "lista");

    /** Con seguimiento: en camino (con el camión) y listas para entrega (recorrido planificado, sin el camión). */
    private static final java.util.Set<String> CON_SEGUIMIENTO = java.util.Set.of("transito", "lista");

    private final EntidadApi api;

    public EntidadController(EntidadApi api) {
        this.api = api;
    }

    @GetMapping("/necesidades")
    public String necesidades(@RequestParam(defaultValue = "vigentes") String vista, Model model,
                              @RequestParam(required = false) String q, @RequestParam(required = false) String tipo,
                              @RequestParam(required = false) String estado, @RequestParam(required = false) String orden,
                              @RequestParam(defaultValue = "0") int pagina, @RequestParam(required = false) Integer tamanio,
                              jakarta.servlet.http.HttpServletRequest pedido) {
        List<Necesidad> vigentes = api.necesidades(true);
        List<Necesidad> inactivas = api.necesidades(false);
        String vistaValida = "inactivas".equals(vista) ? "inactivas" : "vigentes";
        model.addAttribute("vista", vistaValida);
        model.addAttribute("pestanasNecesidades", List.of(
                com.donatrack.cliente.web.Pestanas.pestana(pedido, "vista", "vigentes", "Vigentes", (long) vigentes.size(), "heart"),
                com.donatrack.cliente.web.Pestanas.pestana(pedido, "vista", "inactivas", "Inactivas", (long) inactivas.size(), "clock")));
        agregarNavegacion(model, "necesidades");
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/entidad", false),
                new EnlaceNav("Mis necesidades", "/entidad/necesidades", true)));
        int satisfechas = (int) vigentes.stream().filter(n -> n.cubierta() >= n.solicitada()).count();
        Map<String, List<Periodo>> periodos = new LinkedHashMap<>();
        vigentes.stream().filter(Necesidad::recurrente).forEach(n -> periodos.put(n.codigo(), api.periodos(n)));
        FiltroNecesidades filtro = new FiltroNecesidades(q, tipo, estado, orden);
        model.addAttribute("filtro", filtro);
        model.addAttribute("opcionesTipo", FiltroNecesidades.TIPOS);
        model.addAttribute("opcionesEstado", FiltroNecesidades.ESTADOS);
        model.addAttribute("opcionesOrden", FiltroNecesidades.ORDENES);
        model.addAttribute("totalVigentes", vigentes.size());
        model.addAttribute("totalInactivas", inactivas.size());
        List<Necesidad> vigentesFiltradas = filtro.aplicar(vigentes);
        // Las inactivas no tienen estado de cobertura que filtrar: solo texto, tipo y orden.
        List<Necesidad> inactivasFiltradas = new FiltroNecesidades(q, tipo, null, orden).aplicar(inactivas);
        // De a 10 por página (la pestaña que se ve es la que se pagina).
        int porPagina = tamanio == null ? TAMANIO_NECESIDADES : com.donatrack.cliente.web.Paginacion.tamanioValido(tamanio);
        List<Necesidad> mostradas = "inactivas".equals(vistaValida) ? inactivasFiltradas : vigentesFiltradas;
        int paginaValida = Math.max(0, Math.min(pagina, Math.max(0, (mostradas.size() - 1) / porPagina)));
        model.addAttribute("paginacion", com.donatrack.cliente.web.Paginacion.deLista(mostradas, paginaValida, porPagina, pedido));
        model.addAttribute("totalFiltradas", mostradas.size());
        model.addAttribute("necesidades", "inactivas".equals(vistaValida) ? vigentesFiltradas
                : com.donatrack.cliente.web.Paginacion.recortar(vigentesFiltradas, paginaValida, porPagina));
        model.addAttribute("necesidadesInactivas", "inactivas".equals(vistaValida)
                ? com.donatrack.cliente.web.Paginacion.recortar(inactivasFiltradas, paginaValida, porPagina) : inactivasFiltradas);
        model.addAttribute("periodosNecesidad", periodos);
        model.addAttribute("resumen", List.of(
                new Estadistica("package", vigentes.size(), "Necesidades vigentes"),
                new Estadistica("clock", vigentes.size() - satisfechas, "Necesidades en progreso"),
                new Estadistica("check-circle", satisfechas, "Necesidades satisfechas")));
        return "entidad/necesidades";
    }

    @GetMapping("/donaciones")
    public String donacionesAsignadas(@RequestParam(defaultValue = "0") int pagina,
                                      @RequestParam(required = false) Integer tamanio, Model model,
                                      jakarta.servlet.http.HttpServletRequest pedido) {
        agregarNavegacion(model, "donaciones");
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/entidad", false),
                new EnlaceNav("Donaciones asignadas", "/entidad/donaciones", true)));
        List<DonacionAsignada> donaciones = api.donaciones();
        // Arriba las que están en camino, después las que todavía no salieron (asignadas y listas para entrega); el
        // historial (las terminadas) se pagina.
        List<DonacionAsignada> proximas = donaciones.stream().filter(d -> PROXIMAS.contains(d.estado())).toList();
        List<DonacionAsignada> historial = donaciones.stream()
                .filter(d -> !"transito".equals(d.estado()) && !PROXIMAS.contains(d.estado())).toList();
        model.addAttribute("proximas", api.proximasEntregas(proximas));
        int porPagina = com.donatrack.cliente.web.Paginacion.tamanioValido(tamanio);
        model.addAttribute("donaciones", donaciones);
        List<DonacionAsignada> porConfirmar = donaciones.stream().filter(d -> "transito".equals(d.estado())).toList();
        model.addAttribute("porConfirmar", porConfirmar);
        model.addAttribute("sinPaso", api.sinPasoDelCamion(porConfirmar));
        model.addAttribute("historial", com.donatrack.cliente.web.Paginacion.recortar(historial, pagina, porPagina));
        model.addAttribute("paginacion", com.donatrack.cliente.web.Paginacion.deLista(historial, pagina, porPagina, pedido));
        model.addAttribute("nombreEntidad", api.datosEntidad().razonSocial());
        return "entidad/donaciones";
    }

    @GetMapping("/donaciones/{codigo}/recepcion")
    public String confirmarRecepcion(@PathVariable String codigo, @RequestParam(defaultValue = "recibida") String modo,
                                     Model model, org.springframework.web.servlet.mvc.support.RedirectAttributes redirect) {
        DonacionAsignada donacion = enTraslado(codigo);
        if (api.sinPasoDelCamion(List.of(donacion)).contains(donacion.codigo())) {
            com.donatrack.cliente.web.Avisos.avisar(redirect, "info", "El camión todavía no llegó a tu entidad.",
                    "Vas a poder confirmar la recepción o informar que no llegó cuando el camión llegue a tu entidad.");
            return "redirect:/entidad/donaciones/" + donacion.codigo();
        }
        model.addAttribute("modo", "no-recibida".equals(modo) ? "no-recibida" : "recibida");
        model.addAttribute("tabsRecepcion", List.of(
                new ItemTab("recibida", "La recibimos", "check", "/entidad/donaciones/" + codigo + "/recepcion"),
                new ItemTab("no-recibida", "No la recibimos", "x", "/entidad/donaciones/" + codigo + "/recepcion?modo=no-recibida")));
        agregarNavegacion(model, "donaciones");
        model.addAttribute("donacion", donacion);
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/entidad", false),
                new EnlaceNav("Donaciones asignadas", "/entidad/donaciones", false),
                new EnlaceNav("Confirmar recepción", "/entidad/donaciones/" + codigo + "/recepcion", true)));
        return "entidad/confirmar-recepcion";
    }

    /** Mapa con todas las entregas en camino y las listas para salir hacia la entidad. */
    @GetMapping("/seguimiento")
    public String seguimientos(Model model) {
        List<DonacionAsignada> conRuta = api.donaciones().stream()
                .filter(d -> CON_SEGUIMIENTO.contains(d.estado())).toList();
        return seguimiento(model, conRuta, null);
    }

    /** Mapa de la entrega de una donación en camino o lista para entrega. */
    @GetMapping("/seguimiento/{codigo}")
    public String seguimiento(@PathVariable String codigo, Model model) {
        DonacionAsignada donacion = api.donacion(codigo);
        if (!CON_SEGUIMIENTO.contains(donacion.estado())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Esta donación todavía no tiene una ruta para seguir.");
        }
        return seguimiento(model, List.of(donacion), donacion);
    }

    private String seguimiento(Model model, List<DonacionAsignada> enCamino, DonacionAsignada donacion) {
        agregarNavegacion(model, "donaciones");
        model.addAttribute("donacion", donacion);
        model.addAttribute("entidad", api.datosEntidad());
        List<EntidadApi.Seguimiento> seguimientos = api.seguimientos(enCamino);
        model.addAttribute("seguimientos", seguimientos);
        model.addAttribute("enCamino", seguimientos.stream().filter(EntidadApi.Seguimiento::enCamino).toList());
        model.addAttribute("sinPaso", api.sinPasoDelCamion(enCamino));
        model.addAttribute("sinSalir", seguimientos.stream().filter(s -> !s.enCamino()).toList());
        model.addAttribute("datosMapa", api.mapaRutas(seguimientos));
        model.addAttribute("pasosSeguimiento", List.of("Asignada", "Lista para entrega", "En tránsito", "Entregada"));
        String ruta = donacion == null ? "/entidad/seguimiento" : "/entidad/seguimiento/" + donacion.codigo();
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/entidad", false),
                new EnlaceNav("Donaciones asignadas", "/entidad/donaciones", false),
                new EnlaceNav("Seguimiento", ruta, true)));
        return "entidad/seguimiento";
    }

    private DonacionAsignada enTraslado(String codigo) {
        DonacionAsignada donacion = api.donacion(codigo);
        if (!"transito".equals(donacion.estado())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay una entrega en camino para esta donación.");
        }
        return donacion;
    }

    private void agregarNavegacion(Model model, String activo) {
        model.addAttribute("navEnlaces", NavegacionAreas.pestanasEntidad(activo));
    }

    public record Estadistica(String icono, int valor, String etiqueta) {
    }
}
