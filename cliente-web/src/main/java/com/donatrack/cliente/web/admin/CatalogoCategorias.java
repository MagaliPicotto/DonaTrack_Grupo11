package com.donatrack.cliente.web.admin;

import java.util.List;
import java.util.Map;

import com.donatrack.cliente.ui.Ui.Opcion;

/** Categorías y subcategorías tal como las devuelve el servicio de donaciones, con las opciones de los formularios. */
record CatalogoCategorias(Map<String, List<String>> todas) {

    List<Opcion> opcionesCategoria() {
        return todas.keySet().stream().map(c -> new Opcion(c, c)).toList();
    }

    /** Opciones «Categoría › Subcategoría» con valor «Categoría|Subcategoría» (registro de donaciones). */
    List<Opcion> opcionesSubcategoria() {
        return todas.entrySet().stream()
                .flatMap(e -> e.getValue().stream().map(s -> new Opcion(e.getKey() + "|" + s, e.getKey() + " › " + s)))
                .toList();
    }
}
