package com.donatrack.cliente.web.entidad;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import com.donatrack.cliente.ui.Ui.Opcion;
import com.donatrack.cliente.web.entidad.EntidadApi.Necesidad;

/**
 * Filtro y orden de «Mis necesidades» (entidad). Se aplica en el front: una entidad tiene pocas necesidades.
 *
 * @param texto  busca en la descripción y la subcategoría (sin distinguir mayúsculas ni tildes).
 * @param tipo   recurrente | extraordinaria | null (todas).
 * @param estado activa (falta cubrir) | satisfecha | null (todas).
 * @param orden  recientes (de la última cargada a la primera; default) | antiguas | menos-cubiertas | mas-cubiertas
 *               | nombre.
 */
public record FiltroNecesidades(String texto, String tipo, String estado, String orden) {

    public static final List<Opcion> TIPOS = List.of(
            new Opcion("recurrente", "Recurrentes"), new Opcion("extraordinaria", "Extraordinarias"));
    public static final List<Opcion> ESTADOS = List.of(
            new Opcion("activa", "Activas (falta cubrir)"), new Opcion("satisfecha", "Satisfechas"));
    public static final List<Opcion> ORDENES = List.of(
            new Opcion("recientes", "Última cargada primero"),
            new Opcion("antiguas", "Primera cargada primero"),
            new Opcion("menos-cubiertas", "Menos cubiertas primero"),
            new Opcion("mas-cubiertas", "Más cubiertas primero"),
            new Opcion("nombre", "Nombre (A-Z)"));

    public FiltroNecesidades {
        texto = vacioANull(texto);
        tipo = vacioANull(tipo);
        estado = vacioANull(estado);
        orden = vacioANull(orden) == null ? "recientes" : orden;
    }

    /** Hay algo filtrado u ordenado distinto del default (para mostrar «Limpiar filtros»). */
    public boolean activo() {
        return texto != null || tipo != null || estado != null || !"recientes".equals(orden);
    }

    public List<Necesidad> aplicar(List<Necesidad> necesidades) {
        String buscado = texto == null ? null : normalizar(texto);
        List<Necesidad> filtradas = necesidades.stream()
                .filter(n -> buscado == null || normalizar(n.descripcion() + " " + n.subcategoria()).contains(buscado))
                .filter(n -> tipo == null || tipo.equalsIgnoreCase(n.tipo()))
                .filter(n -> estado == null || ("satisfecha".equals(estado) == satisfecha(n)))
                .toList();
        Comparator<Necesidad> comparador = switch (orden) {
            case "menos-cubiertas" -> Comparator.comparingDouble(FiltroNecesidades::avance);
            case "mas-cubiertas" -> Comparator.comparingDouble(FiltroNecesidades::avance).reversed();
            case "nombre" -> Comparator.comparing(n -> normalizar(n.descripcion()));
            // Las que no tienen fecha de carga (anteriores a guardarla) van como las más viejas.
            case "antiguas" -> Comparator.comparing(Necesidad::fechaAlta,
                    Comparator.nullsFirst(Comparator.<java.time.LocalDateTime>naturalOrder()));
            default -> Comparator.comparing(Necesidad::fechaAlta,
                    Comparator.nullsLast(Comparator.<java.time.LocalDateTime>reverseOrder()));
        };
        return filtradas.stream().sorted(comparador).toList();
    }

    static boolean satisfecha(Necesidad n) {
        return n.cubierta() >= n.solicitada();
    }

    private static double avance(Necesidad n) {
        return n.solicitada() <= 0 ? 1 : (double) n.cubierta() / n.solicitada();
    }

    private static String normalizar(String s) {
        String sinTildes = Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT).trim();
    }

    private static String vacioANull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
