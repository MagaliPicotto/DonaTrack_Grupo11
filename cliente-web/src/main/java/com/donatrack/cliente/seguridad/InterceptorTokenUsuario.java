package com.donatrack.cliente.seguridad;

import java.io.IOException;

import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;

/**
 * Agrega el token del usuario logueado a cada llamada a las APIs (Authorization: Bearer). Si no hay usuario (visitante)
 * la llamada sale sin token y solo llega a endpoints públicos. Si la API responde 401 (sesión cerrada en otro lado o
 * usuario dado de baja) se fuerza un nuevo login.
 */
@Component
public class InterceptorTokenUsuario implements ClientHttpRequestInterceptor {

    private final RenovadorTokens renovador;

    public InterceptorTokenUsuario(RenovadorTokens renovador) {
        this.renovador = renovador;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest pedido, byte[] cuerpo, ClientHttpRequestExecution ejecucion)
            throws IOException {
        UsuarioWeb usuario = UsuarioActual.obtener();
        if (usuario != null) {
            pedido.getHeaders().setBearerAuth(renovador.tokenVigente(usuario));
        }
        ClientHttpResponse respuesta = ejecucion.execute(pedido, cuerpo);
        if (usuario != null && respuesta.getStatusCode().isSameCodeAs(HttpStatus.UNAUTHORIZED)) {
            respuesta.close();
            throw new SesionVencidaException("Tu sesión ya no es válida. Iniciá sesión de nuevo.");
        }
        return respuesta;
    }
}
