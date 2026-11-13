package com.donaciones.serviciodonacionesydonantes.autorizacion.services;

import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import com.donaciones.serviciodonacionesydonantes.autorizacion.models.UsuarioLogueado;

/**
 * Usuario logueado del pedido en curso. El {@code InterceptorAutorizacion} lo guarda como atributo del pedido y los
 * controllers lo leen. Cada pedido tiene sus propios atributos, así que dos pedidos al mismo tiempo no se mezclan, y
 * al terminar el pedido se descarta.
 */
@Service
public class GestorUsuarioActual {

    private static final String ATRIBUTO = GestorUsuarioActual.class.getName();

    public void guardar(UsuarioLogueado usuario) {
        RequestAttributes pedido = RequestContextHolder.getRequestAttributes();
        if (pedido != null) {
            pedido.setAttribute(ATRIBUTO, usuario, RequestAttributes.SCOPE_REQUEST);
        }
    }

    /** Usuario logueado del pedido en curso, o null si es anónimo (endpoint público sin token). */
    public UsuarioLogueado obtener() {
        RequestAttributes pedido = RequestContextHolder.getRequestAttributes();
        if (pedido != null && pedido.getAttribute(ATRIBUTO, RequestAttributes.SCOPE_REQUEST) instanceof UsuarioLogueado usuario) {
            return usuario;
        }
        return null;
    }
}
