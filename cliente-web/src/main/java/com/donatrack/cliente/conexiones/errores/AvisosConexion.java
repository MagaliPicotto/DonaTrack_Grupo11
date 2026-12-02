package com.donatrack.cliente.conexiones.errores;

import java.util.ArrayList;
import java.util.List;

import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.support.RequestContextUtils;

import jakarta.servlet.http.HttpServletRequest;

public final class AvisosConexion {

    /** Nombre del atributo de request / flash que lee el fragmento {@code fragments/toast :: avisosConexion}. */
    public static final String ATRIBUTO = "avisosConexion";

    /** Clave bajo la que los mismos avisos viajan en el flash de un redirect; también la lee el fragmento. */
    public static final String ATRIBUTO_FLASH = "avisosConexionFlash";

    private AvisosConexion() {}

    /** Agrega un aviso al request actual, sin repetir. Fuera de un request web no hace nada. */
    @SuppressWarnings("unchecked")
    public static void agregar(String mensaje) {
        if (mensaje == null || mensaje.isBlank()) {
            return;
        }
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos)) {
            return;
        }
        HttpServletRequest request = atributos.getRequest();
        // Puede llamarse desde varias llamadas en paralelo del mismo pedido (conexiones.EnParalelo).
        synchronized (request) {
            List<String> avisos = (List<String>) request.getAttribute(ATRIBUTO);
            if (avisos == null) {
                avisos = new ArrayList<>();
                request.setAttribute(ATRIBUTO, avisos);
            }
            if (!avisos.contains(mensaje)) {
                avisos.add(mensaje);
            }
            FlashMap salida = RequestContextUtils.getOutputFlashMap(request);
            if (salida != null) {
                salida.put(ATRIBUTO_FLASH, avisos);
            }
        }
    }

}
