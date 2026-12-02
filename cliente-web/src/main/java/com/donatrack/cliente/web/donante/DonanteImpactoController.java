package com.donatrack.cliente.web.donante;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.donatrack.cliente.ui.Ui.EnlaceNav;
import com.donatrack.cliente.ui.Ui.ItemTab;
import com.donatrack.cliente.ui.Ui.Opcion;
import com.donatrack.cliente.web.NavegacionAreas;
import com.donatrack.cliente.web.donante.DonanteApi.Analitica;
import com.donatrack.cliente.web.donante.DonanteApi.PeriodoImpacto;

/**
 * Mi impacto (bocetos 16 y 17): bienes donados, donaciones y organizaciones ayudadas, con gráfico de los últimos 6
 * meses o de las últimas 8 semanas y comparación entre dos semanas. Datos de incentivos (estadísticas y evolución del
 * donante): dos llamadas por pantalla.
 */
@Controller
public class DonanteImpactoController {

    static final int MESES = 6;
    static final int SEMANAS = 8;
    private static final Locale ES = Locale.forLanguageTag("es-AR");

    private final DonanteApi api;

    public DonanteImpactoController(DonanteApi api) {
        this.api = api;
    }

    @GetMapping("/donante/impacto")
    public String impacto(@RequestParam(defaultValue = "mes") String vista,
                          @RequestParam(required = false) String base,
                          @RequestParam(required = false) String comparar,
                          Model model) {
        boolean porSemana = "semana".equals(vista);
        LocalDate hoy = LocalDate.now();
        LocalDate desde = porSemana
                ? hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(SEMANAS - 1L)
                : YearMonth.from(hoy).minusMonths(MESES - 1L).atDay(1);
        List<Periodo> periodos = api.evolucion(desde, hoy, porSemana ? "semana" : "mes").stream()
                .map(p -> new Periodo(p.periodo(), porSemana ? etiquetaSemana(p.periodo()) : etiquetaMes(p.periodo()),
                        p.bienes(), p.donaciones(), p.organizaciones()))
                .toList();
        Analitica totales = api.analitica();

        model.addAttribute("navEnlaces", NavegacionAreas.pestanasDonante("impacto"));
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/donante", false),
                new EnlaceNav("Mi impacto", "/donante/impacto", true)));
        model.addAttribute("vistas", List.of(
                new ItemTab("mes", "Por mes", null, "/donante/impacto?vista=mes"),
                new ItemTab("semana", "Por semana", null, "/donante/impacto?vista=semana")));
        model.addAttribute("vista", porSemana ? "semana" : "mes");
        model.addAttribute("bienesTotales", totales.bienes());
        model.addAttribute("donacionesTotales", totales.donaciones());
        model.addAttribute("entidadesAyudadas", totales.organizaciones());
        model.addAttribute("periodos", periodos);
        model.addAttribute("maximoBienes", Math.max(1, periodos.stream().mapToInt(Periodo::bienes).max().orElse(1)));

        if (porSemana && periodos.size() >= 2) {
            // Por defecto: la semana pasada contra esta.
            Periodo semanaBase = buscar(periodos, base, periodos.get(periodos.size() - 2));
            Periodo semanaComparada = buscar(periodos, comparar, periodos.get(periodos.size() - 1));
            model.addAttribute("opcionesSemana", periodos.stream().map(p -> new Opcion(p.clave(), p.nombre())).toList());
            model.addAttribute("semanaBase", semanaBase);
            model.addAttribute("semanaComparada", semanaComparada);
            model.addAttribute("variacionBienes", Variacion.entre(semanaBase.bienes(), semanaComparada.bienes(), "bienes"));
            model.addAttribute("variacionDonaciones",
                    Variacion.entre(semanaBase.donaciones(), semanaComparada.donaciones(), "don."));
        }
        return "donante/impacto";
    }

    private static Periodo buscar(List<Periodo> periodos, String clave, Periodo porDefecto) {
        return periodos.stream().filter(p -> p.clave().equals(clave)).findFirst().orElse(porDefecto);
    }

    /** "2026-11" → "Noviembre 2026". */
    static String etiquetaMes(String periodo) {
        try {
            YearMonth mes = YearMonth.parse(periodo);
            String nombre = mes.getMonth().getDisplayName(TextStyle.FULL, ES);
            return Character.toUpperCase(nombre.charAt(0)) + nombre.substring(1) + " " + mes.getYear();
        } catch (RuntimeException e) {
            return periodo;
        }
    }

    /** "2026-11-02 al 2026-11-08" → "2 al 8 nov" ("28 oct al 3 nov" si cambia de mes). */
    static String etiquetaSemana(String periodo) {
        try {
            String[] partes = periodo.split(" al ");
            LocalDate inicio = LocalDate.parse(partes[0].trim());
            LocalDate fin = LocalDate.parse(partes[1].trim());
            String mesFin = mesCorto(fin);
            return inicio.getMonth() == fin.getMonth()
                    ? inicio.getDayOfMonth() + " al " + fin.getDayOfMonth() + " " + mesFin
                    : inicio.getDayOfMonth() + " " + mesCorto(inicio) + " al " + fin.getDayOfMonth() + " " + mesFin;
        } catch (RuntimeException e) {
            return periodo;
        }
    }

    private static String mesCorto(LocalDate fecha) {
        return fecha.getMonth().getDisplayName(TextStyle.SHORT, ES).replace(".", "");
    }

    /** clave: el período tal como lo devuelve incentivos (sirve para elegirlo en la comparación). */
    public record Periodo(String clave, String nombre, int bienes, int donaciones, int organizaciones) {
    }

    /** Diferencia entre dos períodos, con texto listo para mostrar (por ejemplo «−52 bienes (−65%)»). */
    public record Variacion(int desde, int hasta, String texto, boolean subio) {

        static Variacion entre(int desde, int hasta, String unidad) {
            int diferencia = hasta - desde;
            long porcentaje = desde == 0 ? 0 : Math.round(diferencia * 100.0 / desde);
            String signo = diferencia > 0 ? "+" : (diferencia < 0 ? "−" : "");
            String texto = signo + Math.abs(diferencia) + " " + unidad
                    + (desde == 0 ? "" : " (" + signo + Math.abs(porcentaje) + "%)");
            return new Variacion(desde, hasta, texto, diferencia >= 0);
        }
    }

}
