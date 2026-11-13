package com.donatrack.cliente.web.entidad;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

import com.donatrack.cliente.ui.Ui.EnlaceNav;
import com.donatrack.cliente.ui.Ui.Opcion;

@Controller
@RequestMapping("/entidad")
public class EntidadController {

    private static final String NOMBRE_ENTIDAD = "Hogar San José";

    private static final List<NecesidadMock> NECESIDADES = List.of(
            new NecesidadMock("NEC-001", "Abastecimiento de la despensa", "Arroz y legumbres", "kg",
                    50, 32, "Recurrente", "Mensual", "success"),
            new NecesidadMock("NEC-002", "Kits para higiene personal", "Higiene personal", "kits",
                    30, 18, "Extraordinaria", "Campaña de invierno", "info"),
            new NecesidadMock("NEC-003", "Ropa de cama para camas nuevas", "Ropa de cama", "unidades",
                    12, 12, "Recurrente", "Trimestral", "success"));

    private static final List<DonacionEntidadMock> DONACIONES = List.of(
            new DonacionEntidadMock("DT-2026-033", "Artículos de higiene personal", "Higiene", "Higiene personal",
                    "11/11/2026", "transito", "En tránsito", "orange", "25", "kits"),
            new DonacionEntidadMock("DT-2026-040", "Alimentos secos para despensa", "Alimentos", "Arroz y legumbres",
                    "10/11/2026", "lista", "Lista para entrega", "info", "10", "cajas"),
            new DonacionEntidadMock("DT-2026-029", "Elementos de higiene", "Higiene", "Higiene personal",
                    "07/11/2026", "asignada", "Asignada", "info", "8", "kits"));

    @GetMapping("/necesidades")
    public String necesidades(Model model) {
        agregarNavegacion(model, "necesidades");
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/", false),
                new EnlaceNav("Mis necesidades", "/entidad/necesidades", true)));
        model.addAttribute("necesidades", NECESIDADES);
        model.addAttribute("resumen", List.of(
                new Estadistica("package", NECESIDADES.size(), "Necesidades registradas"),
                new Estadistica("clock", 2, "Necesidades en progreso"),
                new Estadistica("check-circle", 1, "Necesidades satisfechas")));
        model.addAttribute("tiposNecesidad", List.of(
                new Opcion("RECURRENTE", "Recurrente"),
                new Opcion("EXTRAORDINARIA", "Extraordinaria")));
        model.addAttribute("subcategorias", List.of(
                new Opcion("Arroz y legumbres", "Arroz y legumbres"),
                new Opcion("Higiene personal", "Higiene personal"),
                new Opcion("Ropa de cama", "Ropa de cama")));
        model.addAttribute("periodos", List.of(
                new Opcion("SEMANAL", "Semanal"),
                new Opcion("QUINCENAL", "Quincenal"),
                new Opcion("MENSUAL", "Mensual"),
                new Opcion("TRIMESTRAL", "Trimestral")));
        return "entidad/necesidades";
    }

    @GetMapping("/donaciones")
    public String donacionesAsignadas(Model model) {
        agregarNavegacion(model, "donaciones");
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/", false),
                new EnlaceNav("Donaciones asignadas", "/entidad/donaciones", true)));
        model.addAttribute("donaciones", DONACIONES);
        model.addAttribute("nombreEntidad", NOMBRE_ENTIDAD);
        return "entidad/donaciones";
    }

    @GetMapping("/donaciones/{codigo}/recepcion")
    public String confirmarRecepcion(@PathVariable String codigo, Model model) {
        DonacionEntidadMock donacion = buscarDonacionEnTraslado(codigo);
        agregarNavegacion(model, "donaciones");
        model.addAttribute("donacion", donacion);
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/", false),
                new EnlaceNav("Donaciones asignadas", "/entidad/donaciones", false),
                new EnlaceNav("Confirmar recepción", "/entidad/donaciones/" + codigo + "/recepcion", true)));
        return "entidad/confirmar-recepcion";
    }

    @GetMapping("/seguimiento/{codigo}")
    public String seguimiento(@PathVariable String codigo, Model model) {
        DonacionEntidadMock donacion = buscarDonacionEnTraslado(codigo);
        agregarNavegacion(model, "donaciones");
        model.addAttribute("donacion", donacion);
        model.addAttribute("seguimiento", new SeguimientoMock(
                "AB 123 CD",
                "Camión en ruta · Belgrano, CABA",
                "12/11/2026 · 14:32",
                "12/11/2026 · 15:10",
                "Centro de distribución · Saavedra",
                NOMBRE_ENTIDAD));
        model.addAttribute("pasosSeguimiento", List.of(
                "Registrada", "En depósito", "Asignada", "En tránsito", "Entregada"));
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/", false),
                new EnlaceNav("Donaciones asignadas", "/entidad/donaciones", false),
                new EnlaceNav("Seguimiento", "/entidad/seguimiento/" + codigo, true)));
        return "entidad/seguimiento";
    }

    private DonacionEntidadMock buscarDonacionEnTraslado(String codigo) {
        return DONACIONES.stream()
                .filter(donacion -> donacion.codigo().equals(codigo))
                .filter(donacion -> "transito".equals(donacion.estado()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay una entrega activa para esta donación"));
    }

    private void agregarNavegacion(Model model, String activo) {
        model.addAttribute("navEnlaces", List.of(
                new EnlaceNav("Mis necesidades", "/entidad/necesidades", "necesidades".equals(activo)),
                new EnlaceNav("Donaciones asignadas", "/entidad/donaciones", "donaciones".equals(activo))));
        model.addAttribute("footerEnlaces", List.of(
                new EnlaceNav("Privacidad", "#", false),
                new EnlaceNav("Accesibilidad", "#", false),
                new EnlaceNav("Contacto", "#", false)));
    }

    public record NecesidadMock(
            String codigo,
            String descripcion,
            String subcategoria,
            String unidad,
            int solicitada,
            int cubierta,
            String tipo,
            String periodo,
            String tono) {
    }

    public record DonacionEntidadMock(
            String codigo,
            String nombre,
            String categoria,
            String subcategoria,
            String fecha,
            String estado,
            String estadoEtiqueta,
            String tono,
            String cantidad,
            String unidad) {
    }

    public record SeguimientoMock(
            String patente,
            String ubicacion,
            String ultimaActualizacion,
            String arriboEstimado,
            String origen,
            String destino) {
    }

    public record Estadistica(String icono, int valor, String etiqueta) {
    }
}
