package com.donaciones.serviciodonacionesydonantes.donaciones.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.bien.models.BienPerecedero;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.Donacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.persona.models.Documento;
import com.donaciones.serviciodonacionesydonantes.persona.models.Genero;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoJuridico;
import com.donaciones.serviciodonacionesydonantes.plugins.incentivos.ClienteServicioIncentivos;

class GestorDonacionesTest {

    private final ClienteServicioIncentivos clienteServicioIncentivos = new ClienteServicioIncentivos() {
        @Override
        public void crearPerfilIncentivo(TipoDocumento tipoDocumento, String documento) {
        }

        @Override
        public void actualizarProgresoMision(TipoDocumento tipoDocumento, String documento) {
        }
    };

    private final GestorDonaciones gestor = new GestorDonaciones(
        new GestorAsignacion(new GestorEntidadesBeneficiarias(), null, null),
        clienteServicioIncentivos
    );

    @Test
    void agregarDonacion_guardaLaDonacionYSusSegmentos() {
        Donante donante = donanteHumano(1, "12345678");
        Donacion donacion = donacionConUnBien(donante);

        gestor.agregarDonacion(donacion);

        List<DonacionIndependiente> segmentos = gestor.obtenerDonacionesIndependientes(
            donante,
            null,
            null
        );

        assertEquals(1, donante.getDonaciones().size());
        assertEquals(donacion, donante.getDonaciones().get(0));
        assertEquals(1, segmentos.size());
        assertEquals(donacion, segmentos.get(0).getDonacion());
    }

    @Test
    void obtenerDonacionesIndependientes_filtraPorDonanteYRangoDeFechas() {
        Donante donante = donanteHumano(1, "111");
        Donante otroDonante = donanteHumano(2, "222");

        gestor.agregarDonacion(donacionConUnBien(donante));
        gestor.agregarDonacion(donacionConUnBien(otroDonante));

        DonacionIndependiente delDonante = gestor.obtenerDonacionesIndependientes(donante, null, null).get(0);
        delDonante.setFecha(LocalDate.of(2026, 8, 10));

        List<DonacionIndependiente> enRango = gestor.obtenerDonacionesIndependientes(
            donante,
            LocalDate.of(2026, 8, 1),
            LocalDate.of(2026, 8, 31)
        );
        List<DonacionIndependiente> fueraDeRango = gestor.obtenerDonacionesIndependientes(
            donante,
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 1, 31)
        );

        assertEquals(1, enRango.size());
        assertTrue(fueraDeRango.isEmpty());
    }

    @Test
    void buscarDonacionIndependiente_devuelveElSegmentoConElMismoId() {
        Donante donante = donanteHumano(1, "12345678");
        gestor.agregarDonacion(donacionConUnBien(donante));

        DonacionIndependiente guardada = gestor.obtenerDonacionesIndependientes(donante, null, null).get(0);
        DonacionIndependiente encontrada = gestor.buscarDonacionIndependiente(guardada);

        assertEquals(guardada.getId(), encontrada.getId());
        assertEquals(guardada, encontrada);
    }

    @Test
    void buscarDonacionIndependiente_siNoExisteLanzaExcepcion() {
        DonacionIndependiente inexistente = new DonacionIndependiente(
            99,
            new ArrayList<>(),
            null,
            LocalDate.of(2026, 8, 15),
            null,
            new ArrayList<>()
        );

        assertThrows(IllegalArgumentException.class, () -> gestor.buscarDonacionIndependiente(inexistente));
    }

    @Test
    void obtenerDonacionesIndependientesPersona_filtraPorDocumentoDePersonaHumana() {
        Donante donante = donanteHumano(1, "12345678");
        gestor.agregarDonacion(donacionConUnBien(donante));

        Documento documento = new Documento(TipoDocumento.DNI, "12345678");
        List<DonacionIndependiente> encontradas = gestor.obtenerDonacionesIndependientesPersona(
            documento,
            null,
            null
        );

        assertEquals(1, encontradas.size());
        assertTrue(gestor.obtenerDonacionesIndependientesPersona(
            new Documento(TipoDocumento.DNI, "999"),
            null,
            null
        ).isEmpty());
    }

    @Test
    void obtenerDonacionesIndependientesPersona_enPersonaJuridicaUsaElRepresentante() {
        PersonaHumana representante = personaHumana("40111222");
        PersonaJuridica empresa = new PersonaJuridica(
            new ArrayList<>(),
            null,
            new Documento(TipoDocumento.CUIT, "30712345678"),
            "Empresa SRL",
            List.of(representante),
            TipoJuridico.EMPRESA,
            "Alimentos"
        );
        Donante donante = new Donante(empresa, new ArrayList<>(), 10);
        Donacion donacion = donacionConUnBien(donante);
        donacion.setRepresentante(representante);

        gestor.agregarDonacion(donacion);

        List<DonacionIndependiente> encontradas = gestor.obtenerDonacionesIndependientesPersona(
            new Documento(TipoDocumento.DNI, "40111222"),
            null,
            null
        );

        assertEquals(1, encontradas.size());
        assertTrue(gestor.obtenerDonacionesIndependientesPersona(
            new Documento(TipoDocumento.CUIT, "30712345678"),
            null,
            null
        ).isEmpty());
    }

    private Donante donanteHumano(int id, String numeroDocumento) {
        return new Donante(personaHumana(numeroDocumento), new ArrayList<>(), id);
    }

    private PersonaHumana personaHumana(String numeroDocumento) {
        return new PersonaHumana(
            new ArrayList<>(),
            null,
            new Documento(TipoDocumento.DNI, numeroDocumento),
            "Ana",
            "Perez",
            LocalDate.of(1990, 1, 1),
            Genero.FEMENINO
        );
    }

    private Donacion donacionConUnBien(Donante donante) {
        Subcategoria subcategoria = new Subcategoria("Alimentos", UnidadMedida.UNIDAD);

        return new Donacion(
            donante,
            null,
            "Donacion de prueba",
            List.of(new BienPerecedero(
                subcategoria,
                "Arroz",
                10f,
                null,
                LocalDate.of(2026, 12, 31)
            )),
            new ArrayList<>()
        );
    }
}
