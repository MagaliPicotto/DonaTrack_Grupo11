package com.donaciones.serviciodonacionesydonantes.services;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.models.categoriaModel.Categoria;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.Donacion;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.Contacto;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.Direccion;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.Donante;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.Persona;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.models.entidadModel.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.models.enums.Genero;
import com.donaciones.serviciodonacionesydonantes.models.enums.TipoContacto;
import com.donaciones.serviciodonacionesydonantes.models.enums.TipoDocumento;
import com.donaciones.serviciodonacionesydonantes.models.enums.TipoJuridico;
import com.donaciones.serviciodonacionesydonantes.models.necesidadModel.Necesidad;
import com.donaciones.serviciodonacionesydonantes.models.necesidadModel.NecesidadRecurrente;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadRecurrente;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoContacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;


@Service
public class GestorDonacionesService {
    private List<Donante> donantes;
    private List<EntidadBeneficiaria> entidadesBeneficiarias;
    private List<Categoria> categorias;


    public GestorDonacionesService() {
        this.donantes = new ArrayList<>();
        this.entidadesBeneficiarias = new ArrayList<>();
        this.categorias = new ArrayList<>();
    }

    public Donacion donaciones(){
        return new Donacion();
    }

    public void registrarDonante(Donante donante) {
        this.donantes.add(donante);
    }

    public void registrarEntidadBeneficiaria(EntidadBeneficiaria entidad) {
        this.entidadesBeneficiarias.add(entidad);
    }

    public void registrarDonacion(Donante donante, Donacion donacion) {
        donante.donar(donacion);
    }

    public void registrarNecesidad(EntidadBeneficiaria entidad, Necesidad necesidad) {
        entidad.registrarNecesidad(necesidad);
    }

    public List<DonacionIndependiente> obtenerSegmentosDisponibles(Necesidad necesidad) {
        List<DonacionIndependiente> segmentosDisponibles = new ArrayList<>();

        for (Donante donante : this.donantes) {
            for (Donacion donacion : donante.getDonaciones()) {
                segmentosDisponibles.addAll(donacion.obtenerSegmentosNecesitados(necesidad));
            }
        }

        return segmentosDisponibles;
    }

    public List<Necesidad> obtenerNecesidadesInsatisfechas() {
        List<Necesidad> necesidadesInsatisfechas = new ArrayList<>();

        for (EntidadBeneficiaria entidad : this.entidadesBeneficiarias) {
            necesidadesInsatisfechas.addAll(entidad.obtenerNecesidadesInsatisfechas());
        }

        return necesidadesInsatisfechas;
    }

    public void cubrirNecesidad(Necesidad necesidad) {
        for (DonacionIndependiente segmento : this.obtenerSegmentosDisponibles(necesidad)) {
            if (necesidad.estaSatisfecha()) {
                break;
            }

            segmento.asignar(necesidad);
            necesidad.asignarSegmento(segmento);
        }
    }

    public void finalizarPeriodosNecesidadesVencidos() {
        LocalDate hoy = LocalDate.now();

        for (EntidadBeneficiaria entidad : this.entidadesBeneficiarias) {
            for (Necesidad necesidad : entidad.getNecesidades()) {
                if (necesidad instanceof NecesidadRecurrente necesidadRecurrente) {
                    if (!necesidadRecurrente.getPeriodoActual().calcularFinPeriodo().isAfter(hoy)) {
                        necesidadRecurrente.finalizarPeriodo();
                    }
                }
            }
        }
    }

    public void importarDonantesCSV(String archivo) throws IOException {
        List<String> lineas = Files.readAllLines(Path.of(archivo));

        for (int i = 1; i < lineas.size(); i++) {
            String linea = lineas.get(i).trim();
            if (linea.isEmpty()) {
                continue;
            }

            String[] columnas = linea.split(",");
            if (columnas.length < 5) {
                continue;
            }

            String tipoPersona = columnas[0].trim().toUpperCase();
            TipoDocumento tipoDocumento = TipoDocumento.valueOf(columnas[1].trim().toUpperCase());
            String documento = columnas[2].trim();
            String nombreORazonSocial = columnas[3].trim();
            String email = columnas[4].trim();

            Contacto mail = new Contacto(TipoContacto.MAIL, email);
            List<Contacto> contactos = new ArrayList<>();
            contactos.add(mail);

            Persona persona;
            if ("HUMANA".equals(tipoPersona)) {
                String[] partesNombre = nombreORazonSocial.split(" ", 2);
                String nombre = partesNombre[0];
                String apellido = partesNombre.length > 1 ? partesNombre[1] : "";

                persona = new PersonaHumana(
                    contactos,
                    mail,
                    tipoDocumento,
                    documento,
                    nombre,
                    apellido,
                    LocalDate.now(),
                    Genero.OTRO,
                    new Direccion("", 0, "", "", "", "", "")
                );
            } else {
                persona = new PersonaJuridica(
                    contactos,
                    mail,
                    tipoDocumento,
                    documento,
                    nombreORazonSocial,
                    new ArrayList<>(),
                    TipoJuridico.ONG,
                    ""
                );
            }

            this.registrarDonante(new Donante(persona, new ArrayList<>()));
        }
    }

    public List<Donante> getDonantes() {
        return this.donantes;
    }

    public void setDonantes(List<Donante> donantes) {
        this.donantes = donantes;
    }

    public List<EntidadBeneficiaria> getEntidadesBeneficiarias() {
        return this.entidadesBeneficiarias;
    }

    public void setEntidadesBeneficiarias(List<EntidadBeneficiaria> entidadesBeneficiarias) {
        this.entidadesBeneficiarias = entidadesBeneficiarias;
    }

    public List<Categoria> getCategorias() {
        return this.categorias;
    }

    public void setCategorias(List<Categoria> categorias) {
        this.categorias = categorias;
    }

    public List<DonacionIndependiente> obtenerDonacionesPorFecha(LocalDateTime inicio, LocalDateTime fin) {
        return new ArrayList<>(); // Implementación pendiente
    }
}

