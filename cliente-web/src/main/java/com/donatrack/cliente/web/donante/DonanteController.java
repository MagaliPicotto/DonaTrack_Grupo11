package com.donatrack.cliente.web.donante;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import com.donatrack.cliente.ui.Ui.EnlaceNav;
import com.donatrack.cliente.ui.Ui.Opcion;
import com.donatrack.cliente.web.DatosEntrega;
import com.donatrack.cliente.web.NavegacionAreas;
import com.donatrack.cliente.web.donante.DonanteApi.Donacion;

/**
 * Donaciones del donante (R5): listado con filtros por estado, categoría y subcategoría, detalle con historial y
 * seguimiento en el mapa de las que están en camino (R9). Los datos salen de {@link DonanteApi}.
 */
@Controller
@RequestMapping("/donante")
public class DonanteController {

    private static final Set<String> ESTADOS_EN_CURSO = Set.of("deposito", "asignada", "lista", "transito");

    /** Con seguimiento: en camino (con el camión) y listas para entrega (recorrido planificado, sin el camión). */
    private static final Set<String> CON_SEGUIMIENTO = Set.of("transito", "lista");

    private final DonanteApi api;

    /** Base pública de donaciones: fotos de los bienes en {base}/fotos/bienes/ y de recepción en {base}/fotos/recepcion/. */
    @Value("${app.donaciones.public-url}")
    private String urlPublicaDonaciones;

    public DonanteController(DonanteApi api) {
        this.api = api;
    }

    @GetMapping("/donaciones")
    public String misDonaciones(
            @RequestParam(defaultValue = "todas") String estado,
            @RequestParam(defaultValue = "todas") String categoria,
            @RequestParam(defaultValue = "todas") String subcategoria,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(required = false) Integer tamanio,
            Model model, jakarta.servlet.http.HttpServletRequest pedido) {
        agregarNavegacion(model);
        List<Donacion> todas = api.donaciones(null, null, null);
        List<Donacion> filtradas = todas.stream()
                .filter(d -> "todas".equals(estado) || d.estado().equals(estado))
                .filter(d -> "todas".equals(categoria) || Objects.equals(d.categoria(), categoria))
                .filter(d -> "todas".equals(subcategoria) || Objects.equals(d.subcategoria(), subcategoria))
                .toList();

        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/donante", false),
                new EnlaceNav("Mis donaciones", "/donante/donaciones", true)));
        model.addAttribute("resumen", List.of(
                new Estadistica("package", todas.size(), "Donaciones registradas"),
                new Estadistica("clock", todas.stream().filter(d -> ESTADOS_EN_CURSO.contains(d.estado())).count(), "En curso"),
                new Estadistica("check-circle", todas.stream().filter(d -> "entregada".equals(d.estado())).count(), "Entregadas")));
        int porPagina = com.donatrack.cliente.web.Paginacion.tamanioValido(tamanio);
        model.addAttribute("donaciones", com.donatrack.cliente.web.Paginacion.recortar(filtradas, pagina, porPagina));
        model.addAttribute("paginacion", com.donatrack.cliente.web.Paginacion.deLista(filtradas, pagina, porPagina, pedido));
        model.addAttribute("cantidadResultados", filtradas.size());
        model.addAttribute("estadoSeleccionado", estado);
        model.addAttribute("categoriaSeleccionada", categoria);
        model.addAttribute("subcategoriaSeleccionada", subcategoria);
        model.addAttribute("estados", List.of(
                new Opcion("todas", "Todos los estados"),
                new Opcion("deposito", "En depósito"),
                new Opcion("asignada", "Asignada"),
                new Opcion("lista", "Lista para entrega"),
                new Opcion("transito", "En tránsito"),
                new Opcion("entregada", "Entregada"),
                new Opcion("fallida", "Entrega fallida"),
                new Opcion("vencida", "Vencida")));
        // Las categorías y subcategorías de los filtros son las de sus propias donaciones.
        model.addAttribute("categorias", opciones("Todas las categorías",
                todas.stream().map(Donacion::categoria).toList()));
        model.addAttribute("subcategorias", opciones("Todas las subcategorías",
                todas.stream().map(Donacion::subcategoria).toList()));
        return "donante/mis-donaciones";
    }

    /** Estados con camión: lista para entrega (ruta sin salir), en traslado, entregada o fallida. */
    private static final Set<String> CON_CAMION = Set.of("lista", "transito", "entregada", "fallida");

    /**
     * Camión, entrega prevista, dirección y cómo va el recorrido según logística; en traslado, también la última señal.
     * Sin datos de logística, el camión del historial ("Camión AB123CD"); null si no tiene camión.
     */
    private DatosEntrega datosEntrega(Donacion donacion) {
        if (!CON_CAMION.contains(donacion.estado())) {
            return null;
        }
        String camionHistorial = donacion.historial() == null ? null : donacion.historial().stream()
                .map(DonanteApi.EventoHistorial::detalle).filter(x -> x != null && x.startsWith("Camión "))
                .map(x -> x.substring(7)).reduce((a, b) -> b).orElse(null);
        DatosEntrega datos = api.datosEntrega(donacion);
        if (datos == null) {
            return camionHistorial == null ? null : DatosEntrega.soloCamion(camionHistorial);
        }
        if (datos.camion() == null && camionHistorial != null) {
            datos = datos.conCamion(camionHistorial);
        }
        if ("transito".equals(donacion.estado())) {
            List<DonanteApi.Seguimiento> seguimientos = api.seguimientos(List.of(donacion));
            if (seguimientos != null && !seguimientos.isEmpty() && seguimientos.get(0).enCamino()) {
                datos = datos.conUltimaSenal(seguimientos.get(0).ultimaActualizacion());
            }
        }
        return datos;
    }

    @GetMapping("/donaciones/{codigo}")
    public String detalleDonacion(@PathVariable String codigo, Model model) {
        Donacion donacion = api.donacion(codigo);
        agregarNavegacion(model);
        model.addAttribute("donacion", donacion);
        DonanteApi.Extras extras = api.extras(donacion);
        model.addAttribute("bienes", extras == null || extras.bienes() == null ? List.of() : extras.bienes());
        model.addAttribute("extras", extras);
        model.addAttribute("urlFotosBienes", urlPublicaDonaciones + "/fotos/bienes/");
        model.addAttribute("fotoRecepcion", extras == null || extras.fotoRecepcion() == null ? null
                : urlPublicaDonaciones + "/fotos/recepcion/" + extras.fotoRecepcion());
        model.addAttribute("datosEntrega", datosEntrega(donacion));
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/donante", false),
                new EnlaceNav("Mis donaciones", "/donante/donaciones", false),
                new EnlaceNav("Detalle de donación", "/donante/donaciones/" + donacion.codigo(), true)));
        return "donante/detalle-donacion";
    }

    /** Mapa con todas sus donaciones en camino y listas para salir. */
    @GetMapping("/seguimiento")
    public String seguimientos(Model model) {
        List<Donacion> conRuta = api.donaciones(null, null, null).stream()
                .filter(d -> CON_SEGUIMIENTO.contains(d.estado())).toList();
        return seguimiento(model, conRuta, null);
    }

    @GetMapping("/seguimiento/{codigo}")
    public String seguimientoDonacion(@PathVariable String codigo, Model model) {
        Donacion donacion = api.donacion(codigo);
        if (!CON_SEGUIMIENTO.contains(donacion.estado())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay un seguimiento activo para esta donación");
        }
        return seguimiento(model, List.of(donacion), donacion);
    }

    private String seguimiento(Model model, List<Donacion> enCamino, Donacion donacion) {
        agregarNavegacion(model);
        model.addAttribute("donacion", donacion);
        List<DonanteApi.Seguimiento> seguimientos = api.seguimientos(enCamino);
        model.addAttribute("seguimientos", seguimientos);
        model.addAttribute("enCamino", seguimientos.stream().filter(DonanteApi.Seguimiento::enCamino).toList());
        model.addAttribute("sinSalir", seguimientos.stream().filter(s -> !s.enCamino()).toList());
        model.addAttribute("datosMapa", api.mapaRutas(seguimientos));
        List<EnlaceNav> migas = new ArrayList<>(List.of(
                new EnlaceNav("Inicio", "/donante", false),
                new EnlaceNav("Mis donaciones", "/donante/donaciones", false)));
        // Máximo 3 niveles (E6): el seguimiento cuelga de "Mis donaciones", no del detalle.
        migas.add(new EnlaceNav("Seguimiento", donacion == null ? "/donante/seguimiento"
                : "/donante/seguimiento/" + donacion.codigo(), true));
        model.addAttribute("migas", migas);
        return "donante/seguimiento";
    }

    private static List<Opcion> opciones(String todas, List<String> valores) {
        List<Opcion> opciones = new ArrayList<>();
        opciones.add(new Opcion("todas", todas));
        valores.stream().filter(Objects::nonNull).distinct().sorted(String.CASE_INSENSITIVE_ORDER)
                .forEach(v -> opciones.add(new Opcion(v, v)));
        return opciones;
    }

    private void agregarNavegacion(Model model) {
        model.addAttribute("navEnlaces", NavegacionAreas.pestanasDonante("donaciones"));
    }

    public record Estadistica(String icono, long valor, String etiqueta) {
    }
}
