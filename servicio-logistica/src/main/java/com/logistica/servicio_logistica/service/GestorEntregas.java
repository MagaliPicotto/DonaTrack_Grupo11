package com.logistica.servicio_logistica.service;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.logistica.servicio_logistica.models.Camion;
import com.logistica.servicio_logistica.models.Direccion;
import com.logistica.servicio_logistica.models.DonacionAsignada;
import com.logistica.servicio_logistica.models.Entrega;
import com.logistica.servicio_logistica.models.TipoEstadoEntrega;

@Service
public class GestorEntregas {
    private List<DonacionAsignada> donaciones;
    private List<Entrega> entregas;
    private List<Camion> camionesDisponibles;

    public GestorEntregas() {
        this.donaciones = new ArrayList<>();
        this.entregas = new ArrayList<>();
        this.camionesDisponibles = new ArrayList<>();
    }

    /**
     * Arma las entregas del día siguiente a partir del pool de donaciones ya
     * asignadas (ver {@link #agregarDonaciones}). Agrupa las donaciones por
     * dirección de destino y, si un grupo no entra en un solo camión según la
     * capacidad máxima disponible (volumen/altura/carga), lo reparte en más
     * de una entrega. Las entregas se crean sin camión asignado: eso lo hace
     * {@code GestorRuta.generarRutas()} al armar las rutas del día.
     *
     * No se expone como endpoint REST: la dispara automáticamente
     * {@code GestorRuta.generarEnviosYRutasNocturnas()} en un horario de baja
     * carga (madrugada), justo antes de generar las rutas.
     */
    public List<Entrega> crearEntregas() {
        List<Entrega> nuevasEntregas = new ArrayList<>();
        Date fechaEntrega = manana();

        Map<String, List<DonacionAsignada>> porDireccion = agruparPorDireccion(this.donaciones);

        for (List<DonacionAsignada> grupo : porDireccion.values()) {
            for (List<DonacionAsignada> lote : dividirSegunCapacidad(grupo)) {
                Direccion direccion = lote.get(0).getDireccionAsignada();
                List<Long> idsDonaciones = lote.stream()
                        .map(DonacionAsignada::getIdDonacion)
                        .collect(Collectors.toList());

                Entrega nuevaEntrega = new Entrega(
                        (long) (entregas.size() + 1),
                        fechaEntrega,
                        null, // el camión se asigna al generar las rutas
                        direccion,
                        idsDonaciones
                );
                this.entregas.add(nuevaEntrega);
                nuevasEntregas.add(nuevaEntrega);
            }
        }

        this.donaciones.clear();
        return nuevasEntregas;
    }

    private Date manana() {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DATE, 1);
        return calendar.getTime();
    }

    private Map<String, List<DonacionAsignada>> agruparPorDireccion(List<DonacionAsignada> donaciones) {
        Map<String, List<DonacionAsignada>> grupos = new LinkedHashMap<>();
        for (DonacionAsignada donacion : donaciones) {
            String clave = claveDireccion(donacion.getDireccionAsignada());
            grupos.computeIfAbsent(clave, k -> new ArrayList<>()).add(donacion);
        }
        return grupos;
    }

    private String claveDireccion(Direccion direccion) {
        if (direccion == null) {
            return "";
        }
        return String.join("|",
                String.valueOf(direccion.getCalle()),
                String.valueOf(direccion.getNumero()),
                String.valueOf(direccion.getCiudad()),
                String.valueOf(direccion.getProvincia()),
                String.valueOf(direccion.getPais()),
                String.valueOf(direccion.getCodigoPostal()));
    }

    /**
     * Divide un grupo de donaciones (misma dirección) en lotes que no superen
     * la capacidad máxima (volumen/altura/carga) de los camiones disponibles.
     * Si todavía no hay camiones dados de alta, no se aplica ningún límite y
     * se devuelve un único lote con todo el grupo.
     */
    private List<List<DonacionAsignada>> dividirSegunCapacidad(List<DonacionAsignada> donaciones) {
        int capVolumen = capacidadMaxima(Camion::getVolumen);
        int capAltura = capacidadMaxima(Camion::getAltura);
        int capCarga = capacidadMaxima(Camion::getCarga);

        List<List<DonacionAsignada>> lotes = new ArrayList<>();
        List<DonacionAsignada> loteActual = new ArrayList<>();
        int volumenActual = 0;
        int alturaActual = 0;
        int cargaActual = 0;

        for (DonacionAsignada donacion : donaciones) {
            boolean superaCapacidad = !loteActual.isEmpty() && (
                    (capVolumen > 0 && volumenActual + donacion.getVolumen() > capVolumen)
                    || (capAltura > 0 && alturaActual + donacion.getAltura() > capAltura)
                    || (capCarga > 0 && cargaActual + donacion.getCarga() > capCarga)
            );

            if (superaCapacidad) {
                lotes.add(loteActual);
                loteActual = new ArrayList<>();
                volumenActual = 0;
                alturaActual = 0;
                cargaActual = 0;
            }

            loteActual.add(donacion);
            volumenActual += donacion.getVolumen();
            alturaActual += donacion.getAltura();
            cargaActual += donacion.getCarga();
        }

        if (!loteActual.isEmpty()) {
            lotes.add(loteActual);
        }

        return lotes;
    }

    private int capacidadMaxima(ToIntFunction<Camion> extractor) {
        return camionesDisponibles.stream()
                .mapToInt(extractor)
                .max()
                .orElse(0);
    }

    public void asignarDestinos(Direccion destino) {
        // TODO: implementar lógica de asignación de destinos a donaciones pendientes
    }

    /**
     * Registra en el pool de donaciones asignadas las donaciones que ya fueron
     * decididas para traslado. Estos datos llegan por API con el peso, altura,
     * volumen y dirección de destino ya calculados, desde el servicio externo
     * de donaciones (servicio-donaciones-y-donantes).
     */
    public void agregarDonaciones(List<DonacionAsignada> nuevasDonaciones) {
        if (nuevasDonaciones == null) {
            return;
        }
        this.donaciones.addAll(nuevasDonaciones);
    }

    public Entrega buscarEntregaPorId(Long idEntrega) {
        return entregas.stream()
                .filter(e -> e.getId().equals(idEntrega))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la entrega con id: " + idEntrega));
    }

    /**
     * Busca la entrega que tiene la donación indicada dentro de su carga.
     * Sirve para que, dada una donación, se pueda consultar el estado de la
     * entrega en la que quedó incluida.
     */
    public Entrega buscarEntregaPorDonacion(Long idDonacion) {
        return entregas.stream()
                .filter(e -> e.getCarga().contains(idDonacion))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró una entrega que contenga la donación con id: " + idDonacion));
    }

    public Camion buscarCamion(String patente) {
        return camionesDisponibles.stream()
                .filter(c -> c.getPatente().equals(patente))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el camión con patente: " + patente));
    }

    public void agregarCamion(Camion camion) {
        this.camionesDisponibles.add(camion);
    }

    public void eliminarCamion(String patente) {
        camionesDisponibles.removeIf(c -> c.getPatente().equals(patente));
    }

    public void actualizarEstadoEntrega(Long idEntrega, String nuevoEstado) {
        Entrega entrega = buscarEntregaPorId(idEntrega);
        TipoEstadoEntrega tipoEstado;
        try {
            tipoEstado = TipoEstadoEntrega.valueOf(nuevoEstado);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Estado de entrega inválido: " + nuevoEstado);
        }
        entrega.modificarEstado(tipoEstado);
    }

    public List<Entrega> getEntregas() { return this.entregas; }

    public List<DonacionAsignada> getDonaciones() { return this.donaciones; }

    public List<Camion> getCamionesDisponibles() { return this.camionesDisponibles; }
}
