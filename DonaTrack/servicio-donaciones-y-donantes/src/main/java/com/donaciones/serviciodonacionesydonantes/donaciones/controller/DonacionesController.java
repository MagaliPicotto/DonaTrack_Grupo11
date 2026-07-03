package com.donaciones.serviciodonacionesydonantes.donaciones.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
public class DonacionesController {
    @GetMapping("/donantes/{idDonante}/donaciones")
    public GetDonaciones(
        @PathVariable Long idDonante
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
        @RequestParam(defaultValue = "mes") String agrupacion
    ) {
        return construirRespuestaPerfil(
            gestorPerfilesIncentivoService.configurarVisibilidadInsignias(idDonante, request.visible())
        );
    }

}
