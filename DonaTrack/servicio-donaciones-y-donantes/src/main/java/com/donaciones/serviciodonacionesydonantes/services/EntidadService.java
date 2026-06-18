package com.donaciones.serviciodonacionesydonantes.services;

import com.donaciones.serviciodonacionesydonantes.dto.EntidadDto;
import com.donaciones.serviciodonacionesydonantes.responses.EntidadRes;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class EntidadService {

    private final Map<Integer, EntidadRes> entidades = new HashMap<>();
    private final AtomicInteger idGenerator = new AtomicInteger(1);

    public List<EntidadRes> listar() {
        return new ArrayList<>(entidades.values());
    }

    public EntidadRes obtenerPorId(int id) {
        return entidades.get(id);
    }

    public EntidadRes crear(EntidadDto dto) {
        int id = idGenerator.getAndIncrement();
        EntidadRes res = new EntidadRes(id, dto.getRazonSocial(), dto.getCuit(),
                dto.getRubro(), dto.getEmail(), dto.getTelefono(), dto.getDireccion());
        entidades.put(id, res);
        return res;
    }

    public EntidadRes modificar(int id, EntidadDto dto) {
        EntidadRes existente = entidades.get(id);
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
}