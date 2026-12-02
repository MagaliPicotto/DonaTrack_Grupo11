package com.donatrack.cliente.conexiones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.donatrack.cliente.conexiones.errores.ConexionException;

class EnParaleloTest {

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void devuelveLosResultadosEnElMismoOrden() {
        assertEquals(List.of(2, 4, 6, 8), EnParalelo.mapear(List.of(1, 2, 3, 4), x -> x * 2));
    }

    @Test
    void cadaLlamadaLlevaLaSesionDelUsuarioYElPedidoEnCurso() {
        // Sin esto, las llamadas en paralelo saldrían sin el token del usuario y los avisos no llegarían a la pantalla.
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated("ana", null, List.of()));
        ServletRequestAttributes pedido = new ServletRequestAttributes(new MockHttpServletRequest());
        RequestContextHolder.setRequestAttributes(pedido);

        List<String> usuarios = EnParalelo.mapear(List.of("a", "b", "c"),
                x -> SecurityContextHolder.getContext().getAuthentication().getName());
        List<Object> pedidos = EnParalelo.mapear(List.of("a", "b", "c"), x -> RequestContextHolder.getRequestAttributes());

        assertEquals(List.of("ana", "ana", "ana"), usuarios);
        pedidos.forEach(p -> assertSame(pedido, p));
    }

    @Test
    void correnEnHilosDistintos() {
        Set<String> hilos = ConcurrentHashMap.newKeySet();
        EnParalelo.mapear(List.of(1, 2, 3, 4), x -> {
            hilos.add(Thread.currentThread().getName());
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return x;
        });
        assertTrue(hilos.size() > 1, "Se usó un solo hilo: " + hilos);
    }

    @Test
    void unErrorSeRelanzaIgualQueSinParalelo() {
        ConexionException error = new ConexionException("broker", 500, "Falló", null);
        ConexionException lanzado = assertThrows(ConexionException.class, () -> EnParalelo.mapear(List.of(1, 2), x -> {
            throw error;
        }));
        assertSame(error, lanzado);
    }
}
