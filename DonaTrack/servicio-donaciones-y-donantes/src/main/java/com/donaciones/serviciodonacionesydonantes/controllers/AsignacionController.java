package com.donaciones.serviciodonacionesydonantes.controllers;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.dto.asignacionDto.AsignacionResponseDTO;
import com.donaciones.serviciodonacionesydonantes.dto.asignacionDto.ConfirmarAsignacionRequestDTO;
import com.donaciones.serviciodonacionesydonantes.dto.asignacionDto.EntidadBeneficiariaDTO;
import com.donaciones.serviciodonacionesydonantes.dto.asignacionDto.RankingAlgoritmoDTO;
import com.donaciones.serviciodonacionesydonantes.dto.asignacionDto.RankingResponseDTO;
import com.donaciones.serviciodonacionesydonantes.models.asignacionesModel.AlgoritmoAsignacion;
import com.donaciones.serviciodonacionesydonantes.models.asignacionesModel.Asignacion;
import com.donaciones.serviciodonacionesydonantes.models.asignacionesModel.CompatibilidadSemantica;
import com.donaciones.serviciodonacionesydonantes.models.asignacionesModel.Prioridad;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.Donacion;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.Donante;
import com.donaciones.serviciodonacionesydonantes.models.entidadModel.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.services.AsignacionService;
import com.donaciones.serviciodonacionesydonantes.services.DonacionService;

@RestController
@RequestMapping("/api/asignaciones")
public class AsignacionController {

    private final DonacionService donacionService;

    // DonacionService tiene @Service, Spring lo inyecta solo
    public AsignacionController(DonacionService donacionService) {
        this.donacionService = donacionService;
    }

    // GET /api/asignaciones/ranking
    // Ejecuta ambos algoritmos sobre todos los segmentos no asignados
    // y devuelve el ranking por donación
    @GetMapping("/ranking")
    public ResponseEntity<List<RankingResponseDTO>> obtenerRanking() {
        List<RankingResponseDTO> resultado = new ArrayList<>();

        for (Donante donante : donacionService.getDonantes()) {
            for (Donacion donacion : donante.getDonaciones()) {
                for (DonacionIndependiente segmento : donacion.getSegmentaciones()) {

                    if (segmento.asignado()) continue; // solo los que están en depósito

                    // Instanciamos los algoritmos (no son beans de Spring)
                    List<AlgoritmoAsignacion> algoritmos = List.of(
                        new CompatibilidadSemantica(),
                        new Prioridad()
                    );

                    AsignacionService asignacionService = new AsignacionService(donacion, algoritmos);

                    // Ejecutamos cada algoritmo y armamos los rankings
                    List<RankingAlgoritmoDTO> rankingsPorAlgoritmo = new ArrayList<>();
                    List<List<EntidadBeneficiaria>> resultadosPorAlgoritmo = new ArrayList<>();

                    for (AlgoritmoAsignacion algoritmo : algoritmos) {
                        List<EntidadBeneficiaria> ranking = algoritmo.armarRanking(segmento);
                        resultadosPorAlgoritmo.add(ranking);

                        rankingsPorAlgoritmo.add(new RankingAlgoritmoDTO(
                            algoritmo.getClass().getSimpleName(),
                            ranking.stream().map(this::toEntidadDTO).toList()
                        ));
                    }

                    // Intersección: entidades que aparecen en todos los algoritmos
                    List<EntidadBeneficiaria> enComun = interseccion(resultadosPorAlgoritmo);

                    resultado.add(new RankingResponseDTO(
                        donacion.getDescripcion(),
                        rankingsPorAlgoritmo,
                        enComun.stream().map(this::toEntidadDTO).toList()
                    ));
                }
            }
        }

        return ResponseEntity.ok(resultado);
    }

    // POST /api/asignaciones/ejecutar
    // Mismo que el ranking pero semánticamente indica "ejecutar a demanda"
    // En futuras entregas acá iría la lógica asincrónica (scheduler)
    @PostMapping("/ejecutar")
    public ResponseEntity<List<RankingResponseDTO>> ejecutarAlgoritmos() {
        return obtenerRanking(); // delega al mismo proceso
    }

    // POST /api/asignaciones/confirmar
    // El admin elige la entidad beneficiaria final para una donación
    @PostMapping("/confirmar")
    public ResponseEntity<AsignacionResponseDTO> confirmarAsignacion(
            @RequestBody ConfirmarAsignacionRequestDTO request) {

        // Buscar donante por documento
        Donante donante = donacionService.getDonantes().stream()
                .filter(d -> d.getPersona().getDocumento().equals(request.documentoDonante()))
                .findFirst()
                .orElse(null);

        if (donante == null) {
            return ResponseEntity.notFound().build();
        }

        // Buscar la donación por descripción
        Donacion donacion = donante.getDonaciones().stream()
                .filter(d -> d.getDescripcion().equals(request.descripcionDonacion()))
                .findFirst()
                .orElse(null);

        if (donacion == null) {
            return ResponseEntity.notFound().build();
        }

        // Buscar la entidad beneficiaria elegida por el admin
        EntidadBeneficiaria entidad = donacionService.getEntidadesBeneficiarias().stream()
                .filter(e -> e.getPersonaJuridica().getRazonSocial()
                        .equalsIgnoreCase(request.razonSocialEntidad()))
                .findFirst()
                .orElse(null);

        if (entidad == null) {
            return ResponseEntity.notFound().build();
        }

        // Instanciamos AsignacionService con la donacion concreta
        AsignacionService asignacionService = new AsignacionService(donacion, new ArrayList<>());
        Asignacion asignacion = asignacionService.asignar(entidad);

        return ResponseEntity.ok(new AsignacionResponseDTO(
                donacion.getDescripcion(),
                entidad.getPersonaJuridica().getRazonSocial(),
                asignacion.getFecha()
        ));
    }

    private EntidadBeneficiariaDTO toEntidadDTO(EntidadBeneficiaria entidad) {
        return new EntidadBeneficiariaDTO(
                entidad.getPersonaJuridica().getRazonSocial(),
                entidad.getPersonaJuridica().getDocumento(),
                entidad.obtenerNecesidadesInsatisfechas().size()
        );
    }

    // Devuelve las entidades que aparecen en el resultado de todos los algoritmos
    private List<EntidadBeneficiaria> interseccion(List<List<EntidadBeneficiaria>> listas) {
        if (listas.isEmpty()) return new ArrayList<>();

        List<EntidadBeneficiaria> base = new ArrayList<>(listas.get(0));
        for (int i = 1; i < listas.size(); i++) {
            base.retainAll(listas.get(i));
        }
        return base;
    }
}