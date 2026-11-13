package com.donatrack.cliente.conexiones;

import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.donatrack.cliente.seguridad.InterceptorTokenUsuario;

/**
 * Arma los {@link RestClient} de cada servicio. El timeout de lectura se define al crear el cliente, no por
 * request; por eso cada {@link Conexion} tiene dos: uno con timeout y otro sin límite de lectura.
 * El timeout de conexión se mantiene en ambos.
 */
@Component
public class FabricaClientes {

    private final Duration timeout;
    private final HttpClient httpClient;
    private InterceptorTokenUsuario token;

    public FabricaClientes(Duration timeout) {
        this.timeout = timeout;
        // HTTP/1.1: soporta PATCH sin vueltas y evita el upgrade h2c sobre conexiones sin TLS.
        this.httpClient = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(timeout).build();
    }

    @Autowired
    FabricaClientes(@Value("${app.conexiones.timeout-segundos:30}") long segundos) {
        this(Duration.ofSeconds(segundos));
    }

    /** Agrega el token del usuario logueado a todas las llamadas (no está en los tests que arman la fábrica a mano). */
    @Autowired(required = false)
    void setToken(InterceptorTokenUsuario token) {
        this.token = token;
    }

    public RestClient crear(String urlBase, boolean conTimeoutDeLectura) {
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(httpClient);
        if (conTimeoutDeLectura) {
            fabrica.setReadTimeout(timeout);
        }
        RestClient.Builder builder = RestClient.builder().requestFactory(fabrica);
        if (token != null) {
            builder.requestInterceptor(token);
        }
        if (urlBase != null && !urlBase.isBlank()) {
            builder.baseUrl(urlBase);
        }
        return builder.build();
    }

    /** Segundos de timeout (mínimo 1), para el texto del aviso. */
    public long timeoutSegundos() {
        return Math.max(1, timeout.toSeconds());
    }

}
