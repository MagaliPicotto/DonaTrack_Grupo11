package com.donatrack.cliente.publico.api.mock;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.donatrack.cliente.publico.api.EntidadesPublicasApi;
import com.donatrack.cliente.publico.api.dto.Entidad;
import com.donatrack.cliente.publico.api.dto.Necesidad;

/** Mock de EntidadesPublicasApi. El filtro por texto simula el que haría el backend. */
@Component
@Profile("!api")
public class EntidadesPublicasApiMock implements EntidadesPublicasApi {

    @Override
    public List<Entidad> listar(String texto) {
        if (texto == null || texto.isBlank()) {
            return DatosDemo.ENTIDADES;
        }
        String buscado = normalizar(texto);
        return DatosDemo.ENTIDADES.stream()
                .filter(e -> normalizar(e.razonSocial()).contains(buscado)
                        || normalizar(e.direccion().ciudad()).contains(buscado))
                .toList();
    }

    @Override
    public Optional<Entidad> buscar(UUID id) {
        return DatosDemo.ENTIDADES.stream().filter(e -> e.id().equals(id)).findFirst();
    }

    @Override
    public List<Necesidad> necesidadesVigentes(UUID idEntidad) {
        return DatosDemo.NECESIDADES.getOrDefault(idEntidad, List.of()).stream()
                .filter(n -> !n.satisfecha())
                .toList();
    }

    private static String normalizar(String texto) {
        String sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT).trim();
    }

}
