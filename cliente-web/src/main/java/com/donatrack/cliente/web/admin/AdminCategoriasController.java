package com.donatrack.cliente.web.admin;

import static com.donatrack.cliente.web.admin.AdminDonacionesController.tieneValor;

import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.ui.Ui.Opcion;
import com.donatrack.cliente.web.admin.AdminApi.SubcategoriaInfo;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Catálogo de categorías y subcategorías (boceto 58). Cada subcategoría se muestra con su unidad y con lo que se
 * pide al donarla; se agregan desde un pop-up. Los nombres de subcategoría son únicos en todo el catálogo.
 */
@Controller
public class AdminCategoriasController {

    private final AdminApi api;

    public AdminCategoriasController(AdminApi api) {
        this.api = api;
    }

    private static final String CATALOGO = "redirect:/admin/categorias";

    /** Qué se pide al donar un bien de la subcategoría. */
    static final List<Opcion> OPCIONES_DATO = List.of(
            new Opcion("VENCIMIENTO", "Fecha de vencimiento"),
            new Opcion("ESTADO", "Nuevo o usado"),
            new Opcion("NINGUNO", "Nada más"));

    /** Una subcategoría tal como se muestra: "Arroz · kg · Fecha de vencimiento". */
    public record SubcategoriaVista(String nombre, String unidad, String dato) {
    }

    /** Una categoría con sus subcategorías. */
    public record CategoriaVista(String nombre, List<SubcategoriaVista> subcategorias) {
    }

    @GetMapping("/admin/categorias")
    public String catalogo(Model model) {
        AdminVista.preparar(model, AdminVista.CATEGORIAS);
        List<SubcategoriaInfo> infos = api.subcategoriasInfo();
        List<CategoriaVista> categorias = new ArrayList<>();
        api.categorias().entrySet().stream()
                .sorted(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                .forEach(c -> categorias.add(new CategoriaVista(c.getKey(), c.getValue().stream()
                        .sorted(String.CASE_INSENSITIVE_ORDER)
                        .map(s -> vista(c.getKey(), s, infos)).toList())));
        model.addAttribute("categorias", categorias);
        model.addAttribute("opcionesCategoria", categorias.stream().map(c -> new Opcion(c.nombre(), c.nombre())).toList());
        model.addAttribute("opcionesUnidad", AdminDatos.opcionesUnidad());
        model.addAttribute("opcionesDato", OPCIONES_DATO);
        return "admin/categorias";
    }

    private static SubcategoriaVista vista(String categoria, String nombre, List<SubcategoriaInfo> infos) {
        Optional<SubcategoriaInfo> info = infos.stream()
                .filter(i -> i.categoria().equalsIgnoreCase(categoria) && i.nombre().equalsIgnoreCase(nombre)).findFirst();
        String dato = info.map(SubcategoriaInfo::datoRequerido).orElse(null);
        return new SubcategoriaVista(nombre, AdminDatos.unidadEtiqueta(info.map(SubcategoriaInfo::unidad).orElse("UNIDAD")),
                OPCIONES_DATO.stream().filter(o -> o.valor().equals(dato)).map(Opcion::etiqueta).findFirst().orElse("Nada más"));
    }

    @PostMapping("/admin/categorias")
    public String agregarCategoria(@RequestParam(required = false) String categoria, RedirectAttributes redirect) {
        if (!tieneValor(categoria)) {
            AdminVista.avisar(redirect, "danger", "No se agregó la categoría.", "Escribí el nombre de la categoría.");
        } else if (api.categorias().keySet().stream().anyMatch(c -> c.equalsIgnoreCase(categoria.trim()))) {
            AdminVista.avisar(redirect, "danger", "La categoría «" + categoria.trim() + "» ya existe.", "Elegí otro nombre o agregale subcategorías.");
        } else {
            try {
                api.crearCategoria(categoria.trim());
                AdminVista.avisar(redirect, "success", "Categoría «" + categoria.trim() + "» agregada.",
                        "Agregale subcategorías con el botón «Subcategoría» de su tarjeta.");
            } catch (ConexionException e) {
                AdminVista.avisar(redirect, "danger", "No se agregó la categoría.",
                        e.getEstado() == 409 ? "Ya existe una categoría con ese nombre." : e.getMessage());
            }
        }
        return CATALOGO;
    }

    /** Alta desde el pop-up: la categoría viene como campo del formulario. */
    @PostMapping("/admin/categorias/subcategorias")
    public String agregarSubcategoriaDesdeDialogo(@RequestParam(required = false) String categoria,
                                                  @RequestParam(required = false) String subcategoria,
                                                  @RequestParam(required = false) String unidad,
                                                  @RequestParam(required = false) String dato, RedirectAttributes redirect) {
        return agregarSubcategoria(categoria, subcategoria, unidad, dato, redirect);
    }

    @PostMapping("/admin/categorias/{categoria}/subcategorias")
    public String agregarSubcategoria(@PathVariable String categoria, @RequestParam(required = false) String subcategoria,
                                      @RequestParam(required = false) String unidad,
                                      @RequestParam(required = false) String dato, RedirectAttributes redirect) {
        if (!tieneValor(categoria) || !api.categorias().containsKey(categoria)) {
            AdminVista.avisar(redirect, "danger", "No se agregó la subcategoría.", "Elegí una categoría del catálogo.");
            return CATALOGO;
        }
        if (!tieneValor(subcategoria)) {
            AdminVista.avisar(redirect, "danger", "No se agregó la subcategoría.", "Escribí su nombre.");
            return CATALOGO;
        }
        String nombre = subcategoria.trim();
        Optional<String> duena = api.categorias().entrySet().stream()
                .filter(c -> c.getValue().stream().anyMatch(s -> s.equalsIgnoreCase(nombre)))
                .map(Map.Entry::getKey).findFirst();
        if (duena.isPresent()) {
            AdminVista.avisar(redirect, "danger", "«" + nombre + "» ya existe en " + duena.get() + ".",
                    "Los nombres de subcategoría no se repiten en todo el catálogo. Usá uno más específico, por ejemplo «"
                            + nombre + " de " + categoria.toLowerCase() + "».");
            return CATALOGO;
        }
        try {
            api.crearSubcategoria(categoria, nombre, tieneValor(unidad) ? unidad : "UNIDAD", dato);
            AdminVista.avisar(redirect, "success", "Subcategoría «" + nombre + "» agregada a " + categoria + ".", null);
        } catch (ConexionException e) {
            AdminVista.avisar(redirect, "danger", "No se agregó la subcategoría.",
                    e.getEstado() == 409 ? "Ya existe una subcategoría llamada «" + nombre + "»." : e.getMessage());
        }
        return CATALOGO;
    }
}
