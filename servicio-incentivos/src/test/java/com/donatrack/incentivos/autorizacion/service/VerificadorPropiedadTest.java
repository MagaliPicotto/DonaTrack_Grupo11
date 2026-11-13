package com.donatrack.incentivos.autorizacion.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donatrack.incentivos.autorizacion.dominio.Rol;
import com.donatrack.incentivos.autorizacion.dominio.UsuarioLogueado;
import com.donatrack.incentivos.donaciones.client.ClienteServicioDonaciones;
import com.donatrack.incentivos.donaciones.client.dto.PersonaDeUsuarioResponse;
import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.excepciones.SinPermisoException;

class VerificadorPropiedadTest {

    private static final UUID ID_PROPIA = new UUID(0, 1);
    private static final UUID ID_AJENA = new UUID(0, 2);

    @Test
    void adminPasaConCualquierPersona() {
        assertDoesNotThrow(() -> verificador(new UsuarioLogueado("adm", "a@x.com", Rol.ADMIN)).exigirPersona(ID_AJENA));
    }

    @Test
    void servicioPasaConCualquierPersona() {
        assertDoesNotThrow(() -> verificador(new UsuarioLogueado(null, null, Rol.SERVICIO)).exigirPersona(ID_AJENA));
    }

    @Test
    void donantePasaConSuPropiaPersona() {
        assertDoesNotThrow(() -> verificador(donante()).exigirPersona(ID_PROPIA));
    }

    @Test
    void donanteNoPuedeVerOtraPersona() {
        assertThrows(SinPermisoException.class, () -> verificador(donante()).exigirPersona(ID_AJENA));
    }

    @Test
    void usuarioSinPersonaRecibe403() {
        UsuarioLogueado sinPersona = new UsuarioLogueado("u-sin-persona", "s@x.com", Rol.DONANTE);
        assertThrows(SinPermisoException.class, () -> verificador(sinPersona).exigirPersona(ID_PROPIA));
    }

    private static UsuarioLogueado donante() {
        return new UsuarioLogueado("u-donante", "d@x.com", Rol.DONANTE);
    }

    private static VerificadorPropiedad verificador(UsuarioLogueado usuario) {
        GestorUsuarioActual gestor = new GestorUsuarioActual() {
            @Override
            public UsuarioLogueado obtener() {
                return usuario;
            }
        };
        ClienteServicioDonaciones donaciones = new ClienteServicioDonaciones() {
            @Override
            public HistorialDonaciones obtenerDonacionesPersona(UUID idPersona, LocalDate desde, LocalDate hasta) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Optional<PersonaDeUsuarioResponse> obtenerPersonaDeUsuario(String idUsuario) {
                return "u-donante".equals(idUsuario)
                    ? Optional.of(new PersonaDeUsuarioResponse(ID_PROPIA, idUsuario, "HUMANA", ID_PROPIA, null))
                    : Optional.empty();
            }
        };
        return new VerificadorPropiedad(gestor, donaciones);
    }
}
