package com.donatrack.cliente.publico.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.servlet.error.DefaultErrorAttributes;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Página de error con el diseño de DonaTrack (reemplaza la de Spring): dirección inexistente (404), sin acceso (403)
 * o falla inesperada (500). Está en el paquete público para tener la misma cabecera que el resto del sitio.
 * <p>
 * Los errores de conexión con los servicios los resuelve antes ConexionExceptionHandler.
 */
@Controller
public class ErroresController implements ErrorController {

    private static final Logger log = LoggerFactory.getLogger(ErroresController.class);

    @RequestMapping("/error")
    public String error(HttpServletRequest pedido, HttpServletResponse respuesta, Model model) {
        int estado = estado(pedido);
        if (estado >= 500) {
            Object excepcion = pedido.getAttribute(RequestDispatcher.ERROR_EXCEPTION);
            if (excepcion == null) {
                excepcion = pedido.getAttribute(DefaultErrorAttributes.class.getName() + ".ERROR");
            }
            log.error("Error {} al atender {}", estado, pedido.getAttribute(RequestDispatcher.ERROR_REQUEST_URI),
                excepcion instanceof Throwable causa ? causa : null);
        }
        respuesta.setStatus(estado);
        Error error = Error.de(estado);
        model.addAttribute("errorEstado", estado);
        model.addAttribute("errorTitulo", error.titulo);
        model.addAttribute("errorTexto", error.texto);
        model.addAttribute("errorIcono", error.icono);
        model.addAttribute("errorTono", error.tono);
        return "publico/error";
    }

    private static int estado(HttpServletRequest pedido) {
        Object codigo = pedido.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        if (codigo instanceof Integer numero && numero >= 400) {
            return numero;
        }
        return HttpStatus.INTERNAL_SERVER_ERROR.value();
    }

    private enum Error {
        NO_ENCONTRADA("No encontramos esa página",
                "Puede que el enlace esté mal escrito o que lo que buscás ya no esté disponible.", "search", "info"),
        SIN_PERMISO("No tenés permiso para ver esto",
                "Esta información es de otra cuenta. Si creés que es un error, cerrá sesión y entrá con la cuenta correcta.",
                "shield", "peligro"),
        PEDIDO_INVALIDO("No pudimos procesar el pedido",
                "Algún dato llegó incompleto o con un formato que no esperábamos. Volvé atrás e intentá de nuevo.",
                "alert-circle", "peligro"),
        INESPERADO("Algo salió mal",
                "Tuvimos un problema al mostrar esta página. Intentá de nuevo en unos minutos.", "alert-circle", "peligro");

        private final String titulo;
        private final String texto;
        private final String icono;
        private final String tono;

        Error(String titulo, String texto, String icono, String tono) {
            this.titulo = titulo;
            this.texto = texto;
            this.icono = icono;
            this.tono = tono;
        }

        static Error de(int estado) {
            if (estado == 404 || estado == 405) {
                return NO_ENCONTRADA;
            }
            if (estado == 401 || estado == 403) {
                return SIN_PERMISO;
            }
            return estado < 500 ? PEDIDO_INVALIDO : INESPERADO;
        }
    }
}
