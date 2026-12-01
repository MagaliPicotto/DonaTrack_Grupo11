package com.donaciones.serviciodonacionesydonantes.donaciones.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.bien.models.Bien;
import com.donaciones.serviciodonacionesydonantes.bien.models.BienPerecedero;
import com.donaciones.serviciodonacionesydonantes.bien.models.BienUsable;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.Entregado;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;

/** Arma las respuestas de donaciones. Busca la asignación para completar fecha y entidad. */
@Component
public class DonacionResponseMapper {

    private final GestorAsignacion gestorAsignacion;

    public DonacionResponseMapper(GestorAsignacion gestorAsignacion) {
        this.gestorAsignacion = gestorAsignacion;
    }

    public DonacionResponse de(DonacionIndependiente donacion) {
        Subcategoria subcategoria = donacion.getSubcategoria();
        Asignacion asignacion = gestorAsignacion.buscarRealizada(donacion.getId()).orElse(null);
        EntidadBeneficiaria entidad = asignacion == null ? null : asignacion.getEntidad();
        Entregado entregado = donacion.estadoActual() instanceof Entregado e ? e : null;

        return new DonacionResponse(
            donacion.getId(),
            donacion.getDonacion() == null ? null : donacion.getDonacion().getId(),
            idDonante(donacion),
            nombreDonante(donacion),
            donacion.getDonacion() == null ? null : donacion.getDonacion().getDescripcion(),
            subcategoria == null ? null : subcategoria.getCategoria(),
            subcategoria == null ? null : subcategoria.getNombre(),
            donacion.cantidadTotal(),
            donacion.getTipoEstadoDonacion() == null ? null : donacion.getTipoEstadoDonacion().name(),
            donacion.getFecha(),
            asignacion == null || asignacion.getFecha() == null ? null : asignacion.getFecha().toLocalDate(),
            donacion.getFechaVencimiento(),
            entidad == null ? null : entidad.getId(),
            entidad == null ? null : entidad.getPersonaJuridica().getRazonSocial(),
            entidad == null ? null : entidad.getPersonaJuridica().getDocumento().getDetalle(),
            entregado == null ? null : entregado.getRutaFotoEntrega(),
            bienes(donacion.getBienes())
        );
    }

    public List<DonacionResponse> de(List<DonacionIndependiente> donaciones) {
        return donaciones.stream().map(this::de).toList();
    }

    public List<BienResponse> bienes(List<Bien> bienes) {
        if (bienes == null) {
            return List.of();
        }
        return bienes.stream().map(this::bien).toList();
    }

    private BienResponse bien(Bien bien) {
        Subcategoria subcategoria = bien.getSubCategoria();
        LocalDate fechaVencimiento = bien instanceof BienPerecedero perecedero
            ? perecedero.getFechaVencimiento()
            : null;
        Boolean usado = bien instanceof BienUsable usable ? usable.getUsado() : null;

        return new BienResponse(
            bien instanceof BienPerecedero ? "PERECEDERO" : "USABLE",
            subcategoria == null ? null : subcategoria.getNombre(),
            subcategoria == null || subcategoria.getUnidadMedida() == null
                ? null
                : subcategoria.getUnidadMedida().name(),
            bien.getDescripcion(),
            bien.getCantidad(),
            bien.getRutaFoto(),
            fechaVencimiento,
            usado
        );
    }

    private static String nombreDonante(DonacionIndependiente donacion) {
        if (donacion.getDonacion() == null || donacion.getDonacion().getDonante() == null) {
            return null;
        }
        Persona persona = donacion.getDonacion().getDonante().getPersona();
        if (persona instanceof PersonaHumana humana) {
            return humana.getNombre() + " " + humana.getApellido();
        }
        return persona instanceof PersonaJuridica juridica ? juridica.getRazonSocial() : null;
    }

    private static UUID idDonante(DonacionIndependiente donacion) {
        return donacion.getDonacion() == null || donacion.getDonacion().getDonante() == null
            ? null
            : donacion.getDonacion().getDonante().getId();
    }
}
