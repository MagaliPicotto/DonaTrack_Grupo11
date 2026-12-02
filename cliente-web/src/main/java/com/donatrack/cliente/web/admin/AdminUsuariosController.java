package com.donatrack.cliente.web.admin;

import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.seguridad.UsuarioActual;
import com.donatrack.cliente.seguridad.UsuarioWeb;
import com.donatrack.cliente.web.Paginacion;
import com.donatrack.cliente.web.Pestanas;
import com.donatrack.cliente.web.admin.AdminDatos.UsuarioInterno;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Usuarios internos: choferes y administradores (autenticación). Listado por pestaña con buscador, alta, edición y
 * baja, y los dados de baja en su propia pestaña con «Reactivar». A los dos les llega por mail una contraseña temporal
 * que cambian al entrar. Un admin no puede darse de baja a sí mismo.
 */
@Controller
public class AdminUsuariosController {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final AdminApi api;

    public AdminUsuariosController(AdminApi api) {
        this.api = api;
    }

    @GetMapping("/admin/usuarios")
    public String listado(@RequestParam(defaultValue = "choferes") String tipo,
                          @RequestParam(defaultValue = "activos") String estado,
                          @RequestParam(required = false) String q,
                          @RequestParam(defaultValue = "0") int pagina, @RequestParam(required = false) Integer tamanio,
                          Model model, HttpServletRequest pedido) {
        AdminVista.preparar(model, AdminVista.USUARIOS);
        String tipoValido = tipo(tipo);
        String busqueda = q == null ? "" : q.trim();
        boolean bajas = "bajas".equals(estado);
        List<UsuarioInterno> usuarios = api.usuariosInternos(tipoValido, bajas).stream()
                .filter(u -> busqueda.isEmpty() || contiene(u.nombreCompleto() + " " + u.email(), busqueda))
                .sorted(java.util.Comparator.comparing(UsuarioInterno::nombreCompleto, String.CASE_INSENSITIVE_ORDER))
                .toList();
        int porPagina = Paginacion.tamanioValido(tamanio);
        model.addAttribute("tipo", tipoValido);
        model.addAttribute("q", busqueda);
        model.addAttribute("usuarios", Paginacion.recortar(usuarios, pagina, porPagina));
        model.addAttribute("paginacion", Paginacion.deLista(usuarios, pagina, porPagina, pedido));
        model.addAttribute("pestanasTipo", List.of(
                Pestanas.pestana(pedido, "tipo", "choferes", "Choferes", null, "truck"),
                Pestanas.pestana(pedido, "tipo", "admins", "Administradores", null, "shield")));
        model.addAttribute("idUsuarioActual", idUsuarioActual());
        model.addAttribute("estado", bajas ? "bajas" : "activos");
        model.addAttribute("pestanasEstado", List.of(
                Pestanas.pestana(pedido, "estado", "activos", "Activos", null, "users"),
                Pestanas.pestana(pedido, "estado", "bajas", "Dados de baja", null, "trash")));
        if ("choferes".equals(tipoValido)) {
            // Qué camiones maneja cada chofer.
            Map<String, List<String>> camiones = new LinkedHashMap<>();
            api.camiones().forEach(c -> c.choferes().forEach(id ->
                    camiones.computeIfAbsent(id, k -> new java.util.ArrayList<>()).add(c.patente())));
            model.addAttribute("camionesPorChofer", camiones);
        }
        return "admin/usuarios/lista";
    }

    // ------------------------------------------------------------ alta

    @GetMapping("/admin/usuarios/nuevo")
    public String nuevo(@RequestParam(defaultValue = "choferes") String tipo, Model model) {
        prepararFormulario(model, tipo(tipo), Map.of(), null);
        return "admin/usuarios/formulario";
    }

    @PostMapping("/admin/usuarios/nuevo")
    public String crear(@RequestParam(defaultValue = "choferes") String tipo, @RequestParam Map<String, String> datos,
                        Model model, RedirectAttributes redirect) {
        String tipoValido = tipo(tipo);
        Map<String, String> errores = validar(datos);
        if (errores.isEmpty()) {
            try {
                if ("admins".equals(tipoValido)) {
                    api.crearAdmin(valor(datos, "nombre"), valor(datos, "apellido"), valor(datos, "email"));
                } else {
                    api.crearChofer(valor(datos, "nombre"), valor(datos, "apellido"), valor(datos, "email"));
                }
            } catch (ConexionException e) {
                errores.put(e.getEstado() == 409 ? "email" : "general",
                        e.getEstado() == 409 ? "Ya hay un usuario con ese email." : e.getMessage());
            }
        }
        if (!errores.isEmpty()) {
            prepararFormulario(model, tipoValido, datos, null);
            model.addAttribute("errores", errores);
            AdminVista.avisar(model, "danger", "No se dio de alta el usuario.", errores.getOrDefault("general", "Revisá los campos marcados."));
            return "admin/usuarios/formulario";
        }
        String nombre = valor(datos, "nombre") + " " + valor(datos, "apellido");
        AdminVista.avisar(redirect, "success", nombre + ("admins".equals(tipoValido) ? " ya es administrador." : " ya es chofer."),
                "admins".equals(tipoValido)
                        ? "Le enviamos a " + valor(datos, "email") + " una contraseña temporal; la cambia al entrar."
                        : "Le enviamos a " + valor(datos, "email") + " una contraseña temporal. Habilitalo en su camión desde Camiones.");
        return "redirect:/admin/usuarios?tipo=" + tipoValido;
    }

    // ------------------------------------------------------------ edición

    @GetMapping("/admin/usuarios/{tipo}/{id}/editar")
    public String editar(@PathVariable String tipo, @PathVariable String id, Model model) {
        UsuarioInterno usuario = buscar(tipo(tipo), id);
        prepararFormulario(model, usuario.tipo(), Map.of("nombre", texto(usuario.nombre()),
                "apellido", texto(usuario.apellido()), "email", texto(usuario.email())), usuario);
        return "admin/usuarios/formulario";
    }

    @PostMapping("/admin/usuarios/{tipo}/{id}/editar")
    public String guardar(@PathVariable String tipo, @PathVariable String id, @RequestParam Map<String, String> datos,
                          Model model, RedirectAttributes redirect) {
        UsuarioInterno usuario = buscar(tipo(tipo), id);
        Map<String, String> errores = validar(datos);
        if (errores.isEmpty()) {
            try {
                api.modificarUsuarioInterno(usuario.tipo(), id, valor(datos, "nombre"), valor(datos, "apellido"), valor(datos, "email"));
            } catch (ConexionException e) {
                errores.put(e.getEstado() == 409 ? "email" : "general",
                        e.getEstado() == 409 ? "Ya hay un usuario con ese email." : e.getMessage());
            }
        }
        if (!errores.isEmpty()) {
            prepararFormulario(model, usuario.tipo(), datos, usuario);
            model.addAttribute("errores", errores);
            AdminVista.avisar(model, "danger", "No se guardaron los cambios.", errores.getOrDefault("general", "Revisá los campos marcados."));
            return "admin/usuarios/formulario";
        }
        AdminVista.avisar(redirect, "success", "Cambios guardados.", valor(datos, "nombre") + " " + valor(datos, "apellido") + " quedó actualizado.");
        return "redirect:/admin/usuarios?tipo=" + usuario.tipo();
    }

    // ------------------------------------------------------------ baja

    @PostMapping("/admin/usuarios/{tipo}/{id}/baja")
    public String darDeBaja(@PathVariable String tipo, @PathVariable String id, RedirectAttributes redirect) {
        UsuarioInterno usuario = buscar(tipo(tipo), id);
        if (id.equals(idUsuarioActual())) {
            AdminVista.avisar(redirect, "warning", "No podés darte de baja a vos mismo.",
                    "Pedile a otro administrador que lo haga.");
            return "redirect:/admin/usuarios?tipo=" + usuario.tipo();
        }
        api.darDeBajaUsuarioInterno(usuario.tipo(), id);
        AdminVista.avisar(redirect, "success", usuario.nombreCompleto() + " fue dado de baja.",
                "Ya no puede iniciar sesión.");
        return "redirect:/admin/usuarios?tipo=" + usuario.tipo();
    }

    @PostMapping("/admin/usuarios/{tipo}/{id}/reactivar")
    public String reactivar(@PathVariable String tipo, @PathVariable String id, RedirectAttributes redirect) {
        UsuarioInterno usuario = buscar(tipo(tipo), id);
        api.reactivarUsuarioInterno(usuario.tipo(), id);
        AdminVista.avisar(redirect, "success", usuario.nombreCompleto() + " volvió a estar activo.",
                "Puede iniciar sesión con su contraseña de siempre.");
        return "redirect:/admin/usuarios?tipo=" + usuario.tipo();
    }

    // ------------------------------------------------------------ utilidades

    private void prepararFormulario(Model model, String tipo, Map<String, String> datos, UsuarioInterno editado) {
        AdminVista.preparar(model, AdminVista.USUARIOS);
        model.addAttribute("tipo", tipo);
        model.addAttribute("datos", datos);
        model.addAttribute("usuarioEditado", editado);
        model.addAttribute("accionFormulario", editado == null
                ? "/admin/usuarios/nuevo?tipo=" + tipo : "/admin/usuarios/" + tipo + "/" + editado.id() + "/editar");
    }

    private static Map<String, String> validar(Map<String, String> datos) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (valor(datos, "nombre").isEmpty()) {
            errores.put("nombre", "Ingresá el nombre.");
        }
        if (valor(datos, "apellido").isEmpty()) {
            errores.put("apellido", "Ingresá el apellido.");
        }
        if (!EMAIL.matcher(valor(datos, "email")).matches()) {
            errores.put("email", "Ingresá un email válido, por ejemplo nombre@donatrack.com.");
        }
        return errores;
    }

    private UsuarioInterno buscar(String tipo, String id) {
        return api.usuarioInterno(tipo, id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró el usuario."));
    }

    private static String tipo(String tipo) {
        return "admins".equals(tipo) ? "admins" : "choferes";
    }

    private static String idUsuarioActual() {
        UsuarioWeb usuario = UsuarioActual.obtener();
        return usuario == null ? null : usuario.getIdUsuario();
    }

    private static String valor(Map<String, String> datos, String campo) {
        String v = datos.get(campo);
        return v == null ? "" : v.trim();
    }

    private static String texto(String v) {
        return v == null ? "" : v;
    }

    private static boolean contiene(String texto, String buscado) {
        return normalizar(texto).contains(normalizar(buscado));
    }

    private static String normalizar(String texto) {
        return Normalizer.normalize(texto == null ? "" : texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase();
    }
}
