package com.donaciones.serviciodonacionesydonantes.donaciones.controller;

import java.time.YearMonth;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Roles;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;

/** Estadísticas de donaciones para el panel del administrador. */
@RestController
@RequestMapping("/estadisticas")
public class EstadisticasDonacionesController {

    private final GestorDonaciones gestorDonaciones;

    public EstadisticasDonacionesController(GestorDonaciones gestorDonaciones) {
        this.gestorDonaciones = gestorDonaciones;
    }

    @Operation(summary = "Entregadas por mes",
        description = "Cantidad de donaciones entregadas en cada mes del rango (inclusive), en una sola consulta. "
            + "Los meses sin entregas vienen en 0. Rango máximo: 24 meses.")
    @Roles({Rol.ADMIN, Rol.SERVICIO})
    @GetMapping("/entregadas")
    public List<CantidadPorMes> entregadasPorMes(
            @Parameter(description = "Mes inicial (yyyy-MM).", example = "2026-07") @RequestParam YearMonth desde,
            @Parameter(description = "Mes final (yyyy-MM).", example = "2026-12") @RequestParam YearMonth hasta) {
        return gestorDonaciones.entregadasPorMes(desde, hasta).entrySet().stream()
            .map(e -> new CantidadPorMes(e.getKey().toString(), e.getValue()))
            .toList();
    }

    /** mes: yyyy-MM. */
    public record CantidadPorMes(String mes, long cantidad) {
    }
}
