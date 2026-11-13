package com.donatrack.cliente.web.admin;

import static com.donatrack.cliente.web.admin.AdminDonacionesController.tieneValor;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;

/**
 * Catálogo de categorías y subcategorías (boceto 58): alta de categorías, alta y baja de subcategorías
 * y eliminación de categorías con confirmación. Avisa con un toast el resultado y los duplicados (boceto 63).
 */
@Controller
public class AdminCategoriasController {

    private static final String CATALOGO = "redirect:/admin/categorias";

    @GetMapping("/admin/categorias")
    public String catalogo(Model model, HttpSession sesion) {
        AdminVista.preparar(model, AdminVista.DONACIONES);
        model.addAttribute("categorias", CategoriasDemo.de(sesion).todas());
        return "admin/categorias";
    }

    @PostMapping("/admin/categorias")
    public String agregarCategoria(@RequestParam(required = false) String categoria,
                                   @RequestParam(required = false) String subcategoria,
                                   HttpSession sesion, RedirectAttributes redirect) {
        CategoriasDemo catalogo = CategoriasDemo.de(sesion);
        if (!tieneValor(categoria)) {
            AdminVista.avisar(redirect, "danger", "No se agregó la categoría.", "Escribí el nombre de la categoría.");
        } else if (catalogo.existe(categoria)) {
            AdminVista.avisar(redirect, "danger", "La categoría «" + categoria.trim() + "» ya existe.", "Elegí otro nombre o agregale subcategorías.");
        } else {
            catalogo.agregarCategoria(categoria, subcategoria);
            AdminVista.avisar(redirect, "success", "Categoría «" + categoria.trim() + "» agregada.",
                    "Ya aparece en el registro de donaciones.");
        }
        return CATALOGO;
    }

    @PostMapping("/admin/categorias/{categoria}/subcategorias")
    public String agregarSubcategoria(@PathVariable String categoria, @RequestParam(required = false) String subcategoria,
                                      HttpSession sesion, RedirectAttributes redirect) {
        if (!tieneValor(subcategoria)) {
            AdminVista.avisar(redirect, "danger", "No se agregó la subcategoría.", "Escribí su nombre.");
        } else if (CategoriasDemo.de(sesion).agregarSubcategoria(categoria, subcategoria)) {
            AdminVista.avisar(redirect, "success", "Subcategoría «" + subcategoria.trim() + "» agregada a " + categoria + ".", null);
        } else {
            AdminVista.avisar(redirect, "danger", "«" + subcategoria.trim() + "» ya está en " + categoria + ".", null);
        }
        return CATALOGO;
    }

    @PostMapping("/admin/categorias/{categoria}/subcategorias/eliminar")
    public String quitarSubcategoria(@PathVariable String categoria, @RequestParam String subcategoria,
                                     HttpSession sesion, RedirectAttributes redirect) {
        CategoriasDemo.de(sesion).quitarSubcategoria(categoria, subcategoria);
        AdminVista.avisar(redirect, "success", "Quitaste «" + subcategoria + "» de " + categoria + ".", null);
        return CATALOGO;
    }

    @PostMapping("/admin/categorias/{categoria}/eliminar")
    public String eliminarCategoria(@PathVariable String categoria, HttpSession sesion, RedirectAttributes redirect) {
        if (CategoriasDemo.de(sesion).eliminarCategoria(categoria)) {
            AdminVista.avisar(redirect, "success", "Categoría «" + categoria + "» eliminada.",
                    "Las donaciones ya registradas conservan su categoría.");
        }
        return CATALOGO;
    }

}
