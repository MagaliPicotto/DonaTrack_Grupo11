package com.donatrack.cliente.web.entidad;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.donatrack.cliente.web.entidad.EntidadController.NecesidadMock;

import jakarta.servlet.http.HttpSession;

/**
 * Necesidades de la entidad para la demostración: parten de los datos de muestra y los cambios
 * (alta, edición, baja lógica y reactivación) quedan en la sesión del usuario. No se persiste nada;
 * al conectar las APIs esto se reemplaza por /necesidades del servicio de donaciones.
 */
public final class NecesidadesDemo implements Serializable {

    private static final String ATRIBUTO = "entidad.necesidades";

    private final List<NecesidadMock> vigentes = new ArrayList<>(EntidadController.NECESIDADES);
    private final List<NecesidadMock> inactivas = new ArrayList<>(List.of(
            new NecesidadMock("NEC-000", "Camperas de abrigo", "Ropa de abrigo", "unidades", 25, 25,
                    "Recurrente", "Mensual", "info")));
    private int siguiente = 4;

    private NecesidadesDemo() {
    }

    public static NecesidadesDemo de(HttpSession sesion) {
        Object guardadas = sesion.getAttribute(ATRIBUTO);
        if (guardadas instanceof NecesidadesDemo demo) {
            return demo;
        }
        NecesidadesDemo demo = new NecesidadesDemo();
        sesion.setAttribute(ATRIBUTO, demo);
        return demo;
    }

    public List<NecesidadMock> vigentes() {
        return List.copyOf(vigentes);
    }

    public List<NecesidadMock> inactivas() {
        return List.copyOf(inactivas);
    }

    public Optional<NecesidadMock> buscar(String codigo) {
        return vigentes.stream().filter(n -> n.codigo().equals(codigo)).findFirst();
    }

    public NecesidadMock agregar(String descripcion, String subcategoria, String unidad, int cantidad, String tipo, String periodo) {
        NecesidadMock nueva = new NecesidadMock(String.format("NEC-%03d", siguiente++), descripcion, subcategoria, unidad,
                cantidad, 0, tipo, periodo, "Recurrente".equals(tipo) ? "info" : "orange");
        vigentes.add(0, nueva);
        return nueva;
    }

    public void reemplazar(String codigo, String descripcion, String subcategoria, String unidad, int cantidad, String periodo) {
        for (int i = 0; i < vigentes.size(); i++) {
            NecesidadMock n = vigentes.get(i);
            if (n.codigo().equals(codigo)) {
                vigentes.set(i, new NecesidadMock(codigo, descripcion, subcategoria, unidad, cantidad,
                        Math.min(n.cubierta(), cantidad), n.tipo(), periodo, n.tono()));
            }
        }
    }

    /** Baja lógica: pasa a «Necesidades inactivas» (boceto 25). */
    public Optional<NecesidadMock> darDeBaja(String codigo) {
        Optional<NecesidadMock> necesidad = buscar(codigo);
        necesidad.ifPresent(n -> {
            vigentes.remove(n);
            inactivas.add(0, n);
        });
        return necesidad;
    }

    /** Vuelve a vigentes (boceto 26). */
    public Optional<NecesidadMock> reactivar(String codigo) {
        Optional<NecesidadMock> necesidad = inactivas.stream().filter(n -> n.codigo().equals(codigo)).findFirst();
        necesidad.ifPresent(n -> {
            inactivas.remove(n);
            vigentes.add(n);
        });
        return necesidad;
    }

    /** Cobertura del período actual y de los tres anteriores de una necesidad recurrente (boceto 27). */
    public static List<Periodo> periodos(NecesidadMock n) {
        String[] meses = {"Noviembre 2026 (actual)", "Octubre 2026", "Septiembre 2026", "Agosto 2026"};
        int[] porcentajes = {n.solicitada() == 0 ? 0 : n.cubierta() * 100 / n.solicitada(), 95, 100, 70};
        List<Periodo> lista = new ArrayList<>();
        for (int i = 0; i < meses.length; i++) {
            int cubierta = i == 0 ? n.cubierta() : n.solicitada() * porcentajes[i] / 100;
            lista.add(new Periodo(meses[i], cubierta, n.solicitada(), Math.min(100, porcentajes[i])));
        }
        return lista;
    }

    public record Periodo(String nombre, int cubierta, int solicitada, int porcentaje) implements Serializable {
    }

}
