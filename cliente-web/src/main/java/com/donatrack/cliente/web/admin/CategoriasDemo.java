package com.donatrack.cliente.web.admin;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.donatrack.cliente.ui.Ui.Opcion;

import jakarta.servlet.http.HttpSession;

/**
 * Catálogo de categorías y subcategorías para la demostración (boceto 58). Parte de los datos de muestra
 * y los cambios quedan en la sesión, así se ven también en el registro de donaciones. No se persiste nada;
 * en la API: /categorias y /categorias/{nombre}/subcategorias del servicio de donaciones.
 */
public final class CategoriasDemo implements Serializable {

    private static final String ATRIBUTO = "admin.categorias";

    private final TreeMap<String, List<String>> categorias = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    private CategoriasDemo() {
        AdminDatos.CATEGORIAS.forEach((categoria, subcategorias) -> categorias.put(categoria, new ArrayList<>(subcategorias)));
    }

    public static CategoriasDemo de(HttpSession sesion) {
        if (sesion.getAttribute(ATRIBUTO) instanceof CategoriasDemo demo) {
            return demo;
        }
        CategoriasDemo demo = new CategoriasDemo();
        sesion.setAttribute(ATRIBUTO, demo);
        return demo;
    }

    public Map<String, List<String>> todas() {
        return categorias;
    }

    public boolean existe(String categoria) {
        return categorias.containsKey(categoria.trim());
    }

    public void agregarCategoria(String categoria, String primeraSubcategoria) {
        List<String> subcategorias = new ArrayList<>();
        if (primeraSubcategoria != null && !primeraSubcategoria.isBlank()) {
            subcategorias.add(primeraSubcategoria.trim());
        }
        categorias.put(categoria.trim(), subcategorias);
    }

    /** @return false si la categoría no existe o la subcategoría ya estaba. */
    public boolean agregarSubcategoria(String categoria, String subcategoria) {
        List<String> lista = categorias.get(categoria);
        if (lista == null || lista.stream().anyMatch(s -> s.equalsIgnoreCase(subcategoria.trim()))) {
            return false;
        }
        lista.add(subcategoria.trim());
        return true;
    }

    public void quitarSubcategoria(String categoria, String subcategoria) {
        List<String> lista = categorias.get(categoria);
        if (lista != null) {
            lista.remove(subcategoria);
        }
    }

    public boolean eliminarCategoria(String categoria) {
        return categorias.remove(categoria) != null;
    }

    public List<Opcion> opcionesCategoria() {
        return categorias.keySet().stream().map(c -> new Opcion(c, c)).toList();
    }

    /** Opciones «Categoría › Subcategoría» con valor «Categoría|Subcategoría» (registro de donaciones). */
    public List<Opcion> opcionesSubcategoria() {
        return categorias.entrySet().stream()
                .flatMap(e -> e.getValue().stream().map(s -> new Opcion(e.getKey() + "|" + s, e.getKey() + " › " + s)))
                .toList();
    }

}
