package com.donaciones.serviciodonacionesydonantes.plugins;

import java.io.IOException;

import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.AutenticacionProperties;

/** Agrega el token interno (Authorization: Bearer) a las llamadas a otros servicios de DonaTrack. */
@Component
public class InterceptorTokenInterno implements ClientHttpRequestInterceptor {

    private final String tokenInterno;

    public InterceptorTokenInterno(AutenticacionProperties propiedades) {
        this.tokenInterno = propiedades.tokenInterno();
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest pedido, byte[] cuerpo, ClientHttpRequestExecution ejecucion)
            throws IOException {
        pedido.getHeaders().setBearerAuth(tokenInterno);
        return ejecucion.execute(pedido, cuerpo);
    }
}
