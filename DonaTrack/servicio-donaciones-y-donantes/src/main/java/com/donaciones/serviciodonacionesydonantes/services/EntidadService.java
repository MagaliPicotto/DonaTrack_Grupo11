package com.donaciones.serviciodonacionesydonantes.services;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.dto.EntidadDto;

@Service
public class EntidadService {

    private final Map<Integer, EntidadDto> entidades = new HashMap<>();
    private final AtomicInteger idGenerator = new AtomicInteger(1);

    public List<EntidadDto> listar() {
        return new ArrayList<>(entidades.values());
    }

    public EntidadDto obtener() {
        List<EntidadDto> conNecesidades = obtenerConNecesidadesInsatisfechas();
        return conNecesidades.isEmpty() ? null : conNecesidades.get(0);
    }

    public EntidadDto crear(EntidadDto dto) {
        int id = idGenerator.getAndIncrement();
        EntidadDto nueva = new EntidadDto(id, dto.getRazonSocial(), dto.getCuit(),
                dto.getRubro(), dto.getEmail(), dto.getTelefono(), dto.getDireccion());
        entidades.put(id, nueva);
        return nueva;
    }

    public EntidadDto modificar(int id, EntidadDto dto) {
        EntidadDto existente = entidades.get(id);
        if (existente == null) return null;
        existente.setRazonSocial(dto.getRazonSocial());
        existente.setCuit(dto.getCuit());
        existente.setRubro(dto.getRubro());
        existente.setEmail(dto.getEmail());
        existente.setTelefono(dto.getTelefono());
        existente.setDireccion(dto.getDireccion());
        return existente;
    }

    public boolean eliminar(int id) {
        return entidades.remove(id) != null;
    }

    public List<EntidadDto> obtenerConNecesidadesInsatisfechas() {
    List<EntidadDto> resultado = new ArrayList<>();
    for (EntidadDto entidad : entidades.values()) {
        if (tieneNecesidadesInsatisfechas(entidad)) {
            resultado.add(entidad);
        }
    }
    return resultado;
} 

private boolean tieneNecesidadesInsatisfechas(EntidadDto entidad) {

   return false; // placeholder hasta que conectemos los services
}

    public EntidadDto obtenerPorId(int id) {
        throw new UnsupportedOperationException("Not supported yet.");
    }
}