package com.donatrack.incentivos.difusiones.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.donatrack.incentivos.difusiones.client.ClienteServicioDifusiones;
import com.donatrack.incentivos.difusiones.dominio.EstadoPublicacionHito;
import com.donatrack.incentivos.difusiones.dominio.PublicacionHito;
import com.donatrack.incentivos.difusiones.dominio.RedSocial;
import com.donatrack.incentivos.difusiones.repository.PublicacionHitoRepository;
import com.donatrack.incentivos.donaciones.client.ClienteServicioDonaciones;
import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.donaciones.dominio.PersonaDonante;
import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;
import com.donatrack.incentivos.misiones.repository.CategoriaDonanteRepository;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;
import com.donatrack.incentivos.perfil.repository.PerfilIncentivoRepository;
import com.donatrack.incentivos.seed.CatalogoMisionesSeed;

/**
 * Con la base real cada lectura trae una copia distinta (no hay un objeto compartido como en los tests en memoria).
 * Sin transacción en el test, igual que en la aplicación.
 */
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class GestorDifusionesPersistenciaTest {

    @Autowired
    private CategoriaDonanteRepository categorias;

    @Autowired
    private PerfilIncentivoRepository perfiles;

    @Autowired
    private PublicacionHitoRepository hitos;

    private GestorDifusiones gestorDifusiones;

    private final ClienteServicioDonaciones clienteDonaciones = new ClienteServicioDonaciones() {
        @Override
        public HistorialDonaciones obtenerDonacionesPersona(UUID idPersona, LocalDate desde, LocalDate hasta) {
            throw new UnsupportedOperationException();
        }

        @Override
        public PersonaDonante obtenerPersona(UUID idPersona) {
            return new PersonaDonante(idPersona, "Ana", "Perez");
        }
    };

    // Igual que el workflow real: n8n llama a los callbacks y recién después responde al webhook.
    private final ClienteServicioDifusiones n8n = publicacion -> {
        gestorDifusiones.registrarImagenGenerada(publicacion.getId(), "http://incentivos/imagen.png");
        gestorDifusiones.registrarResultadoPublicacion(
            publicacion.getId(),
            "https://www.instagram.com/p/hito",
            EstadoPublicacionHito.PUBLICADA,
            null
        );
    };

    @Test
    void loQueGuardanLosCallbacksDeN8NNoSePierdeAlTerminarElEnvio() {
        CategoriaDonante categoria = categorias.saveAll(CatalogoMisionesSeed.categoriasIniciales()).get(0);
        PerfilIncentivo perfil = perfiles.save(
            new PerfilIncentivo(UUID.randomUUID(), categoria, categoria.primeraMision(), true)
        );
        gestorDifusiones = new GestorDifusiones(hitos, clienteDonaciones, n8n);

        PublicacionHito publicada = gestorDifusiones.publicarHito(perfil, categoria.primeraMision(), RedSocial.INSTAGRAM);

        PublicacionHito guardada = hitos.findById(publicada.getId()).orElseThrow();
        assertEquals(EstadoPublicacionHito.PUBLICADA, guardada.getEstado());
        assertEquals("http://incentivos/imagen.png", guardada.getImagenGeneradaUrl());
        assertEquals("https://www.instagram.com/p/hito", guardada.getUrlPublicacion());
    }
}
