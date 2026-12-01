package com.donatrack.cliente;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.donatrack.cliente.seguridad.ClienteAutenticacion;
import com.donatrack.cliente.seguridad.ProveedorAutenticacionDonaTrack;
import com.donatrack.cliente.seguridad.SeguridadWebConfig;
import com.donatrack.cliente.seguridad.TokensSesion;
import com.donatrack.cliente.seguridad.UsuarioWeb;

/**
 * Para los tests de MVC: la seguridad real del front (qué es público y qué rol pide cada área) sin hablar con
 * servicio-autenticacion, y usuarios logueados de cada rol para los pedidos.
 * <p>
 * En un {@code @WebMvcTest}: {@code @Import(SeguridadDePrueba.class)}. En un {@code @SpringBootTest} no hace falta
 * importarla (la seguridad ya está); alcanza con {@link #como}.
 */
@TestConfiguration
@Import(SeguridadWebConfig.class)
public class SeguridadDePrueba {

    public static final UUID ID_DONANTE = UUID.fromString("aaaaaaaa-0000-4000-8000-000000000001");
    public static final UUID ID_ENTIDAD = UUID.fromString("bbbbbbbb-0000-4000-8000-000000000002");

    @Bean
    ClienteAutenticacion clienteAutenticacion() {
        return Mockito.mock(ClienteAutenticacion.class);
    }

    @Bean
    ProveedorAutenticacionDonaTrack proveedorAutenticacion() {
        return Mockito.mock(ProveedorAutenticacionDonaTrack.class);
    }

    /** Usuario logueado con ese rol (DONANTE, ENTIDAD_BENEFICIARIA, ADMIN o CHOFER), con el token CSRF. */
    public static RequestPostProcessor como(String rol) {
        return como(usuario(rol));
    }

    public static RequestPostProcessor como(UsuarioWeb usuario) {
        RequestPostProcessor autenticado = authentication(UsernamePasswordAuthenticationToken.authenticated(usuario, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol()))));
        return pedido -> csrf().postProcessRequest(autenticado.postProcessRequest(pedido));
    }

    /** El donante queda vinculado a {@link #ID_DONANTE} y la entidad a {@link #ID_ENTIDAD}, como tras el login. */
    public static UsuarioWeb usuario(String rol) {
        TokensSesion tokens = new TokensSesion("access", "refresh", Instant.now().plusSeconds(300),
                Instant.now().plusSeconds(1800));
        UUID idPersona = "DONANTE".equals(rol) ? ID_DONANTE : null;
        UUID idEntidad = "ENTIDAD_BENEFICIARIA".equals(rol) ? ID_ENTIDAD : null;
        return new UsuarioWeb("u-" + rol.toLowerCase(), rol.toLowerCase() + "@donatrack.com", rol, idPersona, idEntidad,
                false, tokens);
    }
}
