package com.donatrack.cliente.conexiones;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;

import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

/**
 * Llamadas a los servicios en paralelo en lugar de una detrás de otra. Cada tarea corre con la sesión del usuario
 * (para que la llamada lleve su token) y con el pedido en curso (para que los avisos de error lleguen a la pantalla).
 * Como mucho 8 llamadas a la vez, para no saturar a los servicios.
 */
public final class EnParalelo {

    private static final java.util.concurrent.atomic.AtomicInteger NUMERO = new java.util.concurrent.atomic.AtomicInteger();

    private static final ExecutorService HILOS = Executors.newFixedThreadPool(8, tarea -> {
        Thread hilo = new Thread(tarea, "donatrack-en-paralelo-" + NUMERO.incrementAndGet());
        hilo.setDaemon(true);
        return hilo;
    });

    private EnParalelo() {
    }

    /** Aplica {@code funcion} a cada elemento en paralelo y devuelve los resultados en el mismo orden. */
    public static <T, R> List<R> mapear(Collection<T> elementos, Function<T, R> funcion) {
        if (elementos.size() <= 1) {
            return elementos.stream().map(funcion).toList();
        }
        SecurityContext sesion = SecurityContextHolder.getContext();
        RequestAttributes pedido = RequestContextHolder.getRequestAttributes();
        List<CompletableFuture<R>> tareas = elementos.stream()
                .map(elemento -> CompletableFuture.supplyAsync(() -> conContexto(sesion, pedido, () -> funcion.apply(elemento)), HILOS))
                .toList();
        try {
            return tareas.stream().map(CompletableFuture::join).toList();
        } catch (java.util.concurrent.CompletionException e) {
            // Se relanza el error original (por ejemplo, ConexionException) para que se maneje igual que sin paralelo.
            if (e.getCause() instanceof RuntimeException causa) {
                throw causa;
            }
            throw e;
        }
    }

    private static <R> R conContexto(SecurityContext sesion, RequestAttributes pedido, java.util.function.Supplier<R> tarea) {
        SecurityContextHolder.setContext(sesion);
        RequestContextHolder.setRequestAttributes(pedido);
        try {
            return tarea.get();
        } finally {
            SecurityContextHolder.clearContext();
            RequestContextHolder.resetRequestAttributes();
        }
    }
}
