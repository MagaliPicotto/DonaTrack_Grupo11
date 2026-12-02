package com.donatrack.cliente.web.donante;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.donatrack.cliente.conexiones.EnParalelo;
import com.donatrack.cliente.ui.Ui.EnlaceNav;
import com.donatrack.cliente.web.NavegacionAreas;
import com.donatrack.cliente.web.donante.DonanteApi.Analitica;
import com.donatrack.cliente.web.donante.DonanteApi.Donacion;
import com.donatrack.cliente.web.donante.DonanteApi.Incentivos;
import com.donatrack.cliente.web.donante.DonanteApi.Insignia;
import com.donatrack.cliente.web.donante.DonanteApi.PeriodoImpacto;

/**
 * Mi perfil y estadísticas: totales y posición en el ranking (incentivos), evolución de los últimos 6 meses y
 * comparación del mes actual con el anterior (incentivos), organizaciones a las que llegaron sus donaciones
 * (donaciones) e insignias obtenidas (incentivos). Los cuatro datos se piden en paralelo.
 */
@Controller
@RequestMapping("/donante")
public class DonantePerfilController {

    private static final int ORGANIZACIONES_VISIBLES = 5;

    private final DonanteApi api;

    public DonantePerfilController(DonanteApi api) {
        this.api = api;
    }

    @GetMapping("/perfil")
    @SuppressWarnings("unchecked")
    public String perfil(Model model) {
        LocalDate hoy = LocalDate.now();
        List<Supplier<Object>> pedidos = List.of(
                api::analitica,
                () -> api.evolucion(YearMonth.from(hoy).minusMonths(DonanteImpactoController.MESES - 1L).atDay(1), hoy, "mes"),
                () -> api.donaciones(null, null, null),
                api::incentivos);
        List<Object> respuestas = EnParalelo.mapear(pedidos, Supplier::get);
        Analitica totales = (Analitica) respuestas.get(0);
        List<PeriodoImpacto> meses = (List<PeriodoImpacto>) respuestas.get(1);
        List<Donacion> donaciones = (List<Donacion>) respuestas.get(2);
        Incentivos incentivos = (Incentivos) respuestas.get(3);

        model.addAttribute("navEnlaces", NavegacionAreas.pestanasDonante("perfil"));
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/donante", false),
                new EnlaceNav("Mi perfil", "/donante/perfil", true)));
        model.addAttribute("resumen", List.of(
                new Estadistica("package", String.valueOf(totales.donaciones()), "Donaciones realizadas"),
                new Estadistica("package", String.valueOf(totales.bienes()), "Bienes donados"),
                new Estadistica("building", String.valueOf(totales.organizaciones()), "Organizaciones ayudadas"),
                new Estadistica("trending-up", totales.posicion() == null ? "—" : "#" + totales.posicion(),
                        "Posición en el ranking")));
        model.addAttribute("posicion", totales.posicion());

        List<Mes> evolucion = meses.stream()
                .map(p -> new Mes(DonanteImpactoController.etiquetaMes(p.periodo()), p.donaciones())).toList();
        model.addAttribute("evolucion", evolucion);
        model.addAttribute("maximoEvolucion", Math.max(1, evolucion.stream().mapToInt(Mes::donaciones).max().orElse(1)));

        // Comparación: el último mes (el actual) contra el anterior, con los mismos datos de la evolución.
        if (meses.size() >= 2) {
            PeriodoImpacto actual = meses.get(meses.size() - 1);
            PeriodoImpacto anterior = meses.get(meses.size() - 2);
            model.addAttribute("comparacionTitulo", DonanteImpactoController.etiquetaMes(actual.periodo()).split(" ")[0]
                    + " respecto de " + DonanteImpactoController.etiquetaMes(anterior.periodo()).split(" ")[0].toLowerCase());
            model.addAttribute("comparacion", List.of(
                    new Comparacion("Donaciones", actual.donaciones(), anterior.donaciones()),
                    new Comparacion("Bienes donados", actual.bienes(), anterior.bienes()),
                    new Comparacion("Organizaciones ayudadas", actual.organizaciones(), anterior.organizaciones())));
        } else {
            model.addAttribute("comparacionTitulo", "Este mes respecto del anterior");
            model.addAttribute("comparacion", List.of());
        }

        // Organizaciones: a qué entidades fueron sus donaciones, de la que más recibió a la que menos.
        Map<String, Long> porEntidad = donaciones.stream().map(Donacion::entidad)
                .filter(Objects::nonNull).filter(e -> !e.isBlank() && !"—".equals(e))
                .collect(Collectors.groupingBy(e -> e, LinkedHashMap::new, Collectors.counting()));
        model.addAttribute("organizaciones", porEntidad.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()))
                .limit(ORGANIZACIONES_VISIBLES)
                .map(e -> new Organizacion(e.getKey(), e.getValue()))
                .toList());
        model.addAttribute("totalOrganizaciones", porEntidad.size());

        model.addAttribute("insignias", incentivos.obtenidas().stream().map(Insignia::nombre)
                .filter(Objects::nonNull).toList());
        return "donante/perfil";
    }

    /** valor ya formateado ("12", "#3" o "—"). */
    public record Estadistica(String icono, String valor, String etiqueta) {
    }

    public record Mes(String mes, int donaciones) {
    }

    public record Comparacion(String etiqueta, int actual, int anterior) {
    }

    public record Organizacion(String nombre, long donaciones) {
    }
}
