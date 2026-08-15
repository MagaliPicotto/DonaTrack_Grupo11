package com.donaciones.serviciodonacionesydonantes.donaciones.controller;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.bien.models.Bien;
import com.donaciones.serviciodonacionesydonantes.bien.models.BienPerecedero;
import com.donaciones.serviciodonacionesydonantes.bien.models.BienUsable;
import com.donaciones.serviciodonacionesydonantes.bien.models.Categoria;
import com.donaciones.serviciodonacionesydonantes.bien.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.Donacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.DonacionResponse;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.RegistrarDonacionRequest;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonacionesService;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;

@RestController
public class DonacionesController {

    private final GestorDonacionesService gestorDonacionesService;

    public DonacionesController(GestorDonacionesService gestorDonacionesService) {
        this.gestorDonacionesService = gestorDonacionesService;
    }

    @PostMapping("/donantes/{idDonante}/donaciones")
    public List<DonacionResponse> registrarDonacion(
        @PathVariable Integer idDonante,
        @RequestBody RegistrarDonacionRequest request
    ) {
        Donacion donacionRegistrada = gestorDonacionesService.registrarDonacion(idDonante, construirDonacion(request));

        return donacionRegistrada.getSegmentaciones().stream()
            .map(segmento -> construirRespuestaDonacion(segmento, idDonante))
            .toList();
    }

    @GetMapping("/donantes/{idDonante}/donaciones-independientes")
    public List<DonacionResponse> getDonaciones(
        @PathVariable Integer idDonante,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta
    ) {
        return gestorDonacionesService.obtenerDonacionesIndependientes(idDonante, fechaDesde, fechaHasta).stream()
            .map(donacion -> construirRespuestaDonacion(donacion, idDonante))
            .toList();
    }

    @GetMapping("/personas/{tipoDocumento}/{documento}/donaciones-independientes")
    public List<DonacionResponse> getDonacionesPorDocumento(
        @PathVariable TipoDocumento tipoDocumento,
        @PathVariable String documento,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta
    ) {
        return gestorDonacionesService.obtenerDonacionesIndependientesPersona(
                tipoDocumento,
                documento,
                fechaDesde,
                fechaHasta
            ).stream()
            .map(donacion -> construirRespuestaDonacion(
                donacion,
                donacion.getDonacion() == null || donacion.getDonacion().getDonante() == null
                    ? null
                    : donacion.getDonacion().getDonante().getId()
            ))
            .toList();
    }

    @GetMapping("/donaciones-independientes/{id}")
    public DonacionResponse getDonacionIndependiente(@PathVariable Integer id) {
        DonacionIndependiente donacion = gestorDonacionesService.buscarDonacionIndependiente(id);
        Integer idDonante = donacion.getDonacion() == null || donacion.getDonacion().getDonante() == null
            ? null
            : donacion.getDonacion().getDonante().getId();

        return construirRespuestaDonacion(donacion, idDonante);
    }

    private Donacion construirDonacion(RegistrarDonacionRequest request) {
        PersonaHumana representante = null;
        if (request.representante() != null) {
            representante = new PersonaHumana(
                new ArrayList<>(),
                null,
                null,
                request.representante().nombre(),
                request.representante().apellido(),
                request.representante().fechaNacimiento(),
                request.representante().genero()
            );
        }

        List<Bien> bienes = request.bienes() == null
            ? new ArrayList<>()
            : request.bienes().stream().map(this::construirBien).toList();

        return new Donacion(
            null,
            representante,
            request.descripcion(),
            bienes,
            new ArrayList<>()
        );
    }

    private Bien construirBien(RegistrarDonacionRequest.BienRequest bienRequest) {
        Subcategoria subcategoria = new Subcategoria(
            bienRequest.subcategoria(),
            new Categoria("Categoria", bienRequest.tipoBien()),
            bienRequest.unidad()
        );

        return switch (bienRequest.tipoBien()) {
            case PERECEDERO -> new BienPerecedero(
                subcategoria,
                bienRequest.descripcion(),
                bienRequest.cantidad(),
                bienRequest.rutaFoto(),
                bienRequest.fechaVencimiento()
            );
            case USABLE, COMUN -> new BienUsable(
                subcategoria,
                bienRequest.descripcion(),
                bienRequest.cantidad(),
                bienRequest.rutaFoto(),
                bienRequest.usado()
            );
        };
    }

    private DonacionResponse construirRespuestaDonacion(DonacionIndependiente donacion, Integer idDonante) {
        return new DonacionResponse(
            idDonante,
            donacion.getDonacion() == null ? null : donacion.getDonacion().getDescripcion(),
            donacion.getCriterio().getSubcategoria().getNombre(),
            donacion.cantidadTotal(),
            donacion.getHistorialEstados().get(donacion.getHistorialEstados().size() - 1).getClass().getSimpleName(),
            donacion.getFecha(),
            donacion.getCriterio().getFechaVencimiento()
        );
    }
}
