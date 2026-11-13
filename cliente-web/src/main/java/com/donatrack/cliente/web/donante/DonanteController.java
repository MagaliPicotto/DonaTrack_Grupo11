package com.donatrack.cliente.web.donante;

import java.util.List;
import java.util.Set;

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

@Controller
@RequestMapping("/donante")
public class DonanteController {

    private static final Set<String> ESTADOS_EN_CURSO = Set.of("deposito", "asignada", "transito");

    private static final List<DonacionMock> DONACIONES = List.of(
            new DonacionMock("DT-2026-041", "Alimentos secos para despensa", "Alimentos", "Arroz y legumbres",
                    "04/11/2026", "deposito", "En depósito", "warning", "Esperando asignación", "10", "cajas",
                    List.of(
                            new EventoHistorial("04/11/2026", "Donación registrada", "Registramos tu aporte.", "info"),
                            new EventoHistorial("05/11/2026", "Recibida en depósito", "La donación está esperando una entidad beneficiaria.", "warning"))),
            new DonacionMock("DT-2026-038", "Abrigos de invierno", "Ropa y abrigo", "Camperas",
                    "28/10/2026", "asignada", "Asignada", "info", "Comedor Los Pinos", "12", "unidades",
                    List.of(
                            new EventoHistorial("28/10/2026", "Donación registrada", "Registramos tu aporte.", "info"),
                            new EventoHistorial("29/10/2026", "Recibida en depósito", "La donación quedó disponible para asignación.", "warning"),
                            new EventoHistorial("01/11/2026", "Asignada", "El destino asignado es Comedor Los Pinos.", "info"))),
            new DonacionMock("DT-2026-033", "Artículos de higiene personal", "Higiene", "Higiene personal",
                    "11/11/2026", "transito", "En tránsito", "orange", "Hogar San José", "25", "kits",
                    List.of(
                            new EventoHistorial("11/11/2026", "Donación registrada", "Registramos tu aporte.", "info"),
                            new EventoHistorial("11/11/2026", "Recibida en depósito", "La donación quedó disponible para asignación.", "warning"),
                            new EventoHistorial("12/11/2026", "Asignada", "El destino asignado es Hogar San José.", "info"),
                            new EventoHistorial("12/11/2026", "En tránsito", "La donación inició el recorrido hacia la entidad.", "orange"))),
            new DonacionMock("DT-2026-021", "Frazadas", "Ropa y abrigo", "Ropa de cama",
                    "12/10/2026", "entregada", "Entregada", "success", "Comedor Manos Abiertas", "8", "unidades",
                    List.of(
                            new EventoHistorial("12/10/2026", "Donación registrada", "Registramos tu aporte.", "info"),
                            new EventoHistorial("13/10/2026", "Recibida en depósito", "La donación quedó disponible para asignación.", "warning"),
                            new EventoHistorial("15/10/2026", "Asignada", "El destino asignado es Comedor Manos Abiertas.", "info"),
                            new EventoHistorial("18/10/2026", "Entregada", "La entidad confirmó la recepción.", "success"))),
            new DonacionMock("DT-2026-017", "Alimentos perecederos", "Alimentos", "Lácteos",
                    "08/10/2026", "vencida", "Vencida", "danger", "Sin asignar", "6", "litros",
                    List.of(
                            new EventoHistorial("08/10/2026", "Donación registrada", "Registramos tu aporte.", "info"),
                            new EventoHistorial("08/11/2026", "Vencida", "La donación superó su fecha de vencimiento.", "danger"))));

    @GetMapping("/donaciones")
    public String misDonaciones(
            @RequestParam(defaultValue = "todas") String estado,
            @RequestParam(defaultValue = "todas") String categoria,
            @RequestParam(defaultValue = "todas") String subcategoria,
            Model model) {
        agregarNavegacion(model);

        List<DonacionMock> donacionesFiltradas = DONACIONES.stream()
                .filter(donacion -> "todas".equals(estado) || donacion.estado().equals(estado))
                .filter(donacion -> "todas".equals(categoria) || donacion.categoria().equals(categoria))
                .filter(donacion -> "todas".equals(subcategoria) || donacion.subcategoria().equals(subcategoria))
                .toList();

        long enCurso = DONACIONES.stream()
                .filter(donacion -> ESTADOS_EN_CURSO.contains(donacion.estado()))
                .count();
        long entregadas = DONACIONES.stream()
                .filter(donacion -> "entregada".equals(donacion.estado()))
                .count();

        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/", false),
                new EnlaceNav("Mis donaciones", "/donante/donaciones", true)));
        model.addAttribute("resumen", List.of(
                new Estadistica("package", DONACIONES.size(), "Donaciones registradas"),
                new Estadistica("clock", enCurso, "En curso"),
                new Estadistica("check-circle", entregadas, "Entregadas")));
        model.addAttribute("donaciones", donacionesFiltradas);
        model.addAttribute("cantidadResultados", donacionesFiltradas.size());
        model.addAttribute("estadoSeleccionado", estado);
        model.addAttribute("categoriaSeleccionada", categoria);
        model.addAttribute("subcategoriaSeleccionada", subcategoria);
        model.addAttribute("estados", List.of(
                new Opcion("todas", "Todos los estados"),
                new Opcion("deposito", "En depósito"),
                new Opcion("asignada", "Asignada"),
                new Opcion("transito", "En tránsito"),
                new Opcion("entregada", "Entregada"),
                new Opcion("vencida", "Vencida")));
        model.addAttribute("categorias", List.of(
                new Opcion("todas", "Todas las categorías"),
                new Opcion("Alimentos", "Alimentos"),
                new Opcion("Ropa y abrigo", "Ropa y abrigo"),
                new Opcion("Higiene", "Higiene")));
        model.addAttribute("subcategorias", List.of(
                new Opcion("todas", "Todas las subcategorías"),
                new Opcion("Arroz y legumbres", "Arroz y legumbres"),
                new Opcion("Camperas", "Camperas"),
                new Opcion("Higiene personal", "Higiene personal"),
                new Opcion("Ropa de cama", "Ropa de cama"),
                new Opcion("Lácteos", "Lácteos")));
        return "donante/mis-donaciones";
    }

    @GetMapping("/donaciones/{codigo}")
    public String detalleDonacion(@PathVariable String codigo, Model model) {
        DonacionMock donacion = DONACIONES.stream()
                .filter(item -> item.codigo().equals(codigo))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Donación no encontrada"));

        agregarNavegacion(model);
        model.addAttribute("donacion", donacion);
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/", false),
                new EnlaceNav("Mis donaciones", "/donante/donaciones", false),
                new EnlaceNav("Detalle de donación", "/donante/donaciones/" + donacion.codigo(), true)));
        return "donante/detalle-donacion";
    }

    @GetMapping("/seguimiento/{codigo}")
    public String seguimientoDonacion(@PathVariable String codigo, Model model) {
        DonacionMock donacion = DONACIONES.stream()
                .filter(item -> item.codigo().equals(codigo))
                .findFirst()
                .filter(item -> "transito".equals(item.estado()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay un seguimiento activo para esta donación"));

        agregarNavegacion(model);
        model.addAttribute("donacion", donacion);
        model.addAttribute("seguimiento", new SeguimientoMock(
                "AB 123 CD",
                "Av. Cabildo y Juramento, Belgrano, CABA",
                "12/11/2026 · 14:32",
                "12/11/2026 · 15:10",
                "Centro de distribución · Saavedra",
                donacion.entidad()));
        model.addAttribute("pasosSeguimiento", List.of(
                "Registrada", "En depósito", "Asignada", "En tránsito", "Entregada"));
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/", false),
                new EnlaceNav("Mis donaciones", "/donante/donaciones", false),
                new EnlaceNav("Detalle de donación", "/donante/donaciones/" + donacion.codigo(), false),
                new EnlaceNav("Seguimiento", "/donante/seguimiento/" + donacion.codigo(), true)));
        return "donante/seguimiento";
    }

    private void agregarNavegacion(Model model) {
        model.addAttribute("navEnlaces", List.of(
                new EnlaceNav("Mis donaciones", "/donante/donaciones", true),
                new EnlaceNav("Incentivos", "/donante/incentivos", false),
                new EnlaceNav("Mi perfil", "/donante/perfil", false)));
        model.addAttribute("footerEnlaces", List.of(
                new EnlaceNav("Privacidad", "#", false),
                new EnlaceNav("Accesibilidad", "#", false),
                new EnlaceNav("Contacto", "#", false)));
    }

    public record DonacionMock(
            String codigo,
            String nombre,
            String categoria,
            String subcategoria,
            String fecha,
            String estado,
            String estadoEtiqueta,
            String tono,
            String entidad,
            String cantidad,
            String unidad,
            List<EventoHistorial> historial) {
    }

    public record EventoHistorial(String fecha, String titulo, String detalle, String tono) {
    }

    public record SeguimientoMock(
            String patente,
            String ubicacion,
            String ultimaActualizacion,
            String arriboEstimado,
            String origen,
            String destino) {
    }

    public record Estadistica(String icono, long valor, String etiqueta) {
    }
}
