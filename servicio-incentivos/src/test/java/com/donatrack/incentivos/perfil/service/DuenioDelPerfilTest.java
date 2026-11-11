package com.donatrack.incentivos.perfil.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import com.donatrack.incentivos.donaciones.client.ConsultaPersonaActual;

class DuenioDelPerfilTest {

    private final UUID idDonante = UUID.randomUUID();

    @Test
    void coincideCuandoDonacionesDevuelveEseDonante() {
        DuenioDelPerfil duenio = new DuenioDelPerfil(token -> idDonante);

        assertTrue(duenio.esElDonante(tokenDe("el-token"), idDonante));
    }

    @Test
    void noCoincideConOtroDonanteNiSiDonacionesFalla() {
        ConsultaPersonaActual falla = token -> {
            throw new IllegalStateException("donaciones no respondió");
        };
        DuenioDelPerfil duenio = new DuenioDelPerfil(token -> idDonante);

        assertFalse(duenio.esElDonante(tokenDe("el-token"), UUID.randomUUID()));
        assertFalse(new DuenioDelPerfil(falla).esElDonante(tokenDe("el-token"), idDonante));
        assertFalse(duenio.esElDonante(null, idDonante));
    }

    private static JwtAuthenticationToken tokenDe(String valor) {
        Jwt jwt = Jwt.withTokenValue(valor).header("alg", "none").subject("sub").claim("scope", "openid").build();
        return new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_DONANTE")));
    }
}
