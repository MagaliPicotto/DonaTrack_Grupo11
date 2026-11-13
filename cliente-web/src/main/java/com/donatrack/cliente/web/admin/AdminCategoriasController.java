package com.donatrack.cliente.web.admin;

import static com.donatrack.cliente.web.admin.AdminDonacionesController.tieneValor;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Catálogo de categorías y subcategorías (boceto 58): alta de categorías, alta y baja de subcategorías
 * y eliminación de categorías con confirmación. Avisa con un toast el resultado y los duplicados (boceto 63).
 */
@Controller
public class AdminCategoriasController {

    private final AdminApi api;

    public AdminCategoriasController(AdminApi api) {
        this.api = api;
    }

    private static final String CATALOGO = "redirect:/admin/categorias";

    @GetMapping("/admin/categorias")
    public String catalogo(Model model) {
        AdminVista.preparar(model, AdminVista.DONACIONES);
        model.addAttribute("categorias", api.categorias());
        model.addAttribute("opcionesUnidad", AdminDatos.opcionesUnidad());
        return "admin/categorias";
    }

    @PostMapping("/admin/categorias")
    public String agregarCategoria(@RequestParam(required = false) String categoria,
                                   @RequestParam(required = false) String subcategoria,
                                   @RequestParam(required = false) String unidad,
                                   RedirectAttributes redirect) {
        if (!tieneValor(categoria)) {
            AdminVista.avisar(redirect, "danger", "No se agregó la categoría.", "Escribí el nombre de la categoría.");
        } else if (api.categorias().keySet().stream().anyMatch(c -> c.equalsIgnoreCase(categoria.trim()))) {
            AdminVista.avisar(redirect, "danger", "La categoría «" + categoria.trim() + "» ya existe.", "Elegí otro nombre o agregale subcategorías.");
        } else {
            api.crearCategoria(categoria.trim());
            if (tieneValor(subcategoria)) {
                api.crearSubcategoria(categoria.trim(), subcategoria.trim(), tieneValor(unidad) ? unidad : "UNIDAD");
            }
            AdminVista.avisar(redirect, "success", "Categoría «" + categoria.trim() + "» agregada.",
                    "Ya aparece en el registro de donaciones.");
        }
        return CATALOGO;
    }

    @PostMapping("/admin/categorias/{categoria}/subcategorias")
    public String agregarSubcategoria(@PathVariable String categoria, @RequestParam(required = false) String subcategoria,
                                      @RequestParam(required = false) String unidad, RedirectAttributes redirect) {
        List<String> existentes = api.categorias().getOrDefault(categoria, List.of());
        if (!tieneValor(subcategoria)) {
            AdminVista.avisar(redirect, "danger", "No se agregó la subcategoría.", "Escribí su nombre.");
        } else if (existentes.stream().anyMatch(s -> s.equalsIgnoreCase(subcategoria.trim()))) {
            AdminVista.avisar(redirect, "danger", "«" + subcategoria.trim() + "» ya está en " + categoria + ".", null);
        } else {
            api.crearSubcategoria(categoria, subcategoria.trim(), tieneValor(unidad) ? unidad : "UNIDAD");
            AdminVista.avisar(redirect, "success", "Subcategoría «" + subcategoria.trim() + "» agregada a " + categoria + ".", null);
        }
        return CATALOGO;
    }
}
