package com.donatrack.cliente.web.chofer;

import java.io.Serializable;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.servlet.http.HttpSession;

/**
 * Rutas del día para la demostración (bocetos 53 y 59 a 61). Las comparten el panel del chofer y
 * «Rutas del día» del admin. El avance de la ruta del chofer (iniciar, marcar entregas, finalizar)
 * queda en la sesión del usuario; no se persiste nada. En la API: rutas y entregas del servicio de logística.
 */
public final class RutasDemo implements Serializable {

    public static final String CHOFER_DEMO = "Julián Romero";
    private static final String ATRIBUTO = "chofer.ruta";

    public enum Estado {
        PROGRAMADA("Programada", "success"), EN_CURSO("En curso", "orange"), FINALIZADA("Finalizada", "neutral");

        private final String etiqueta;
        private final String tono;

        Estado(String etiqueta, String tono) {
            this.etiqueta = etiqueta;
            this.tono = tono;
        }

        public String getEtiqueta() {
            return etiqueta;
        }

        public String getTono() {
            return tono;
        }
    }

    public record Parada(int orden, String entidad, String direccion, String codigoDonacion, String carga) implements Serializable {
    }

    public record Ruta(String codigo, String camion, String chofer, String salida, Estado estado, List<Parada> paradas) implements Serializable {

        public String recorrido() {
            return String.join(" → ", paradas.stream().map(Parada::entidad).toList());
        }
    }

    /** Rutas del día con su estado inicial. */
    public static List<Ruta> rutasDelDia() {
        return List.of(
                new Ruta("RUT-118", "AB 123 CD", CHOFER_DEMO, "08:30", Estado.PROGRAMADA, List.of(
                        new Parada(1, "Comedor Escolar Sonrisas", "Av. Sarmiento 1450, Belén de Escobar", "DON-2041", "100 paquetes de fideos secos"),
                        new Parada(2, "Merendero Los Pibes", "Perú 788, San Telmo, CABA", "DON-2042", "50 unidades de conservas"))),
                new Ruta("RUT-119", "EF 456 GH", "Carla Méndez", "07:45", Estado.EN_CURSO, List.of(
                        new Parada(1, "Escuela Rural N°10", "Ruta 6 km 82, Zárate", "DON-2044", "20 bancos escolares"))));
    }

    // ------------------------------------------------------------ avance de la ruta del chofer

    private Estado estado = Estado.PROGRAMADA;
    private final Set<Integer> entregadas = new LinkedHashSet<>();

    private RutasDemo() {
    }

    public static RutasDemo de(HttpSession sesion) {
        if (sesion.getAttribute(ATRIBUTO) instanceof RutasDemo demo) {
            return demo;
        }
        RutasDemo demo = new RutasDemo();
        sesion.setAttribute(ATRIBUTO, demo);
        return demo;
    }

    public static Ruta rutaDelChofer() {
        return rutasDelDia().stream().filter(r -> r.chofer().equals(CHOFER_DEMO)).findFirst().orElseThrow();
    }

    public Estado estado() {
        return estado;
    }

    public Set<Integer> entregadas() {
        return Set.copyOf(entregadas);
    }

    public boolean todasEntregadas() {
        return entregadas.size() == rutaDelChofer().paradas().size();
    }

    public boolean iniciar() {
        if (estado != Estado.PROGRAMADA) {
            return false;
        }
        estado = Estado.EN_CURSO;
        return true;
    }

    public Optional<Parada> marcarEntregada(int orden) {
        if (estado != Estado.EN_CURSO) {
            return Optional.empty();
        }
        Optional<Parada> parada = rutaDelChofer().paradas().stream().filter(p -> p.orden() == orden).findFirst();
        parada.ifPresent(p -> entregadas.add(orden));
        return parada;
    }

    public boolean finalizar() {
        if (estado != Estado.EN_CURSO || !todasEntregadas()) {
            return false;
        }
        estado = Estado.FINALIZADA;
        return true;
    }

}
