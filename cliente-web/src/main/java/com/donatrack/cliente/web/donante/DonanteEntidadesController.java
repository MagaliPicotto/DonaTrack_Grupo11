package com.donatrack.cliente.web.donante;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import com.donatrack.cliente.publico.api.EntidadesPublicasApi;
import com.donatrack.cliente.publico.api.dto.Entidad;
import com.donatrack.cliente.publico.vista.Etiquetas;
import com.donatrack.cliente.ui.Ui.EnlaceNav;
import com.donatrack.cliente.web.NavegacionAreas;
import com.donatrack.cliente.web.Paginacion;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Entidades beneficiarias vistas desde el área del donante: el mismo catálogo y detalle que el sitio público, pero
 * dentro de su panel (con su barra y sus migas), para que no salga del área al consultarlas.
 */
@Controller
public class DonanteEntidadesController {

    private static final Etiquetas ETIQUETAS = new Etiquetas();

    private final EntidadesPublicasApi entidades;

    public DonanteEntidadesController(EntidadesPublicasApi entidades) {
        this.entidades = entidades;
    }

    @GetMapping("/donante/entidades")
    public String listar(@RequestParam(name = "q", required = false) String q,
                         @RequestParam(defaultValue = "0") int pagina, @RequestParam(required = false) Integer tamanio,
                         Model model, HttpServletRequest pedido) {
        String busqueda = q == null ? "" : q.trim();
        int porPagina = Paginacion.tamanioValido(tamanio);
        EntidadesPublicasApi.Resultado resultado = entidades.listar(busqueda, pagina, porPagina);
        comunes(model, List.of(
                new EnlaceNav("Inicio", "/donante", false),
                new EnlaceNav("Entidades", "/donante/entidades", true)));
        model.addAttribute("q", busqueda);
        model.addAttribute("entidades", resultado.contenido());
        model.addAttribute("paginacion", Paginacion.de(pagina, resultado.totalPaginas(), resultado.totalElementos(),
                porPagina, pedido));
        return "donante/entidades";
    }

    @GetMapping("/donante/entidades/{id}")
    public String detalle(@PathVariable String id, Model model) {
        Entidad entidad = uuid(id).flatMap(entidades::buscar)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No encontramos esa entidad."));
        comunes(model, List.of(
                new EnlaceNav("Inicio", "/donante", false),
                new EnlaceNav("Entidades", "/donante/entidades", false),
                new EnlaceNav(entidad.razonSocial(), "/donante/entidades/" + entidad.id(), true)));
        model.addAttribute("entidad", entidad);
        model.addAttribute("necesidades", entidades.necesidadesVigentes(entidad.id()));
        return "donante/entidad-detalle";
    }

    private static void comunes(Model model, List<EnlaceNav> migas) {
        model.addAttribute("navEnlaces", NavegacionAreas.pestanasDonante("entidades"));
        model.addAttribute("migas", migas);
        model.addAttribute("etiquetas", ETIQUETAS);
    }

    private static java.util.Optional<UUID> uuid(String id) {
        try {
            return java.util.Optional.of(UUID.fromString(id));
        } catch (IllegalArgumentException e) {
            return java.util.Optional.empty();
        }
    }
}
