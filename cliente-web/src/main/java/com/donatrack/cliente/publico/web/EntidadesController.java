package com.donatrack.cliente.publico.web;

import java.util.Optional;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import com.donatrack.cliente.publico.api.EntidadesPublicasApi;
import com.donatrack.cliente.publico.api.dto.Entidad;

import jakarta.servlet.http.HttpServletResponse;

/** Catálogo público de entidades beneficiarias y su detalle con necesidades vigentes (R6, vista pública). */
@Controller
public class EntidadesController {

    private final EntidadesPublicasApi entidades;

    public EntidadesController(EntidadesPublicasApi entidades) {
        this.entidades = entidades;
    }

    @GetMapping("/entidades")
    public String listar(@RequestParam(name = "q", required = false) String q,
                         @RequestParam(defaultValue = "0") int pagina, @RequestParam(required = false) Integer tamanio,
                         Model model, jakarta.servlet.http.HttpServletRequest pedido) {
        String busqueda = q == null ? "" : q.trim();
        int porPagina = com.donatrack.cliente.web.Paginacion.tamanioValido(tamanio);
        EntidadesPublicasApi.Resultado resultado = entidades.listar(busqueda, pagina, porPagina);
        model.addAttribute("q", busqueda);
        model.addAttribute("entidades", resultado.contenido());
        model.addAttribute("paginacion", com.donatrack.cliente.web.Paginacion.de(pagina, resultado.totalPaginas(),
                resultado.totalElementos(), porPagina, pedido));
        return "publico/entidades";
    }

    @GetMapping("/entidades/{id}")
    public String detalle(@PathVariable String id, Model model, HttpServletResponse response) {
        Optional<Entidad> entidad = uuid(id).flatMap(entidades::buscar);
        if (entidad.isEmpty()) {
            response.setStatus(HttpStatus.NOT_FOUND.value());
            return "publico/no-encontrada";
        }
        model.addAttribute("entidad", entidad.get());
        model.addAttribute("necesidades", entidades.necesidadesVigentes(entidad.get().id()));
        return "publico/entidad-detalle";
    }

    /** Un id mal formado se trata igual que uno inexistente: página 404 amigable. */
    private static Optional<UUID> uuid(String id) {
        try {
            return Optional.of(UUID.fromString(id));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

}
