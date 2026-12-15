package com.donatrack.cliente.web;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.publico.api.DonacionesPublicasApi;
import com.donatrack.cliente.publico.api.RankingPublicoApi;
import com.donatrack.cliente.publico.api.dto.EstadisticasSistema;
import com.donatrack.cliente.publico.vista.Etiquetas;

/**
 * Landing pública (R1). Los enlaces de la navbar, el usuario de demostración y las etiquetas
 * los agrega com.donatrack.cliente.publico.web.NavegacionPublica.
 */
@Controller
public class InicioController {

    static final int DIAS_DESTACADAS = 30;
    static final int MAX_DESTACADAS = 6;
    static final int FOTOS_VISTA_PREVIA = 4;

    private static final Etiquetas ETIQUETAS = new Etiquetas();

    private final DonacionesPublicasApi donaciones;
    private final RankingPublicoApi ranking;

    public InicioController(DonacionesPublicasApi donaciones, RankingPublicoApi ranking) {
        this.donaciones = donaciones;
        this.ranking = ranking;
    }

    @GetMapping("/")
    public String inicio(Model model) {
        // Cada sección se pide por separado: si un servicio falla (el aviso ya quedó registrado) solo esa sección queda vacía.
        model.addAttribute("estadisticas", estadisticas());
        model.addAttribute("destacadas", conFallback(() -> donaciones
                .entregadasDesde(LocalDate.now().minusDays(DIAS_DESTACADAS), MAX_DESTACADAS)));
        model.addAttribute("top3", conFallback(ranking::top3DelMesAnterior));
        model.addAttribute("mesTop3", LocalDate.now().minusMonths(1).getMonth()
                .getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.forLanguageTag("es-AR")));
        model.addAttribute("fotos", conFallback(() -> donaciones.fotosEntregas(FOTOS_VISTA_PREVIA)));
        return "publico/inicio";
    }

    private List<Estadistica> estadisticas() {
        try {
            EstadisticasSistema.Totales totales = donaciones.estadisticas().totales();
            return List.of(
                    new Estadistica("package", ETIQUETAS.miles(totales.donaciones()), "Donaciones realizadas"),
                    new Estadistica("building", ETIQUETAS.miles(totales.organizacionesAyudadas()), "Organizaciones ayudadas"),
                    new Estadistica("users", ETIQUETAS.miles(totales.donantesActivos()), "Donantes activos"),
                    new Estadistica("trending-up", ETIQUETAS.miles(totales.bienesDonados()), "Bienes donados"));
        } catch (ConexionException e) {
            return List.of();
        }
    }

    private static <T> List<T> conFallback(Supplier<List<T>> origen) {
        try {
            return origen.get();
        } catch (ConexionException e) {
            return List.of();
        }
    }

    public record Estadistica(String icono, String valor, String etiqueta) {
    }

}
