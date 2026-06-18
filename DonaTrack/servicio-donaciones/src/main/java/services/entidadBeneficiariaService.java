package services;

import java.util.ArrayList;
import java.util.List;

import personas.EntidadBeneficiaria;

public class entidadBeneficiariaService {
    private List<EntidadBeneficiaria> entidadesBeneficiarias;

    public entidadBeneficiariaService() {
        this.entidadesBeneficiarias = new ArrayList<>();
    }

    public void crear(EntidadBeneficiaria entidad) {
        this.entidadesBeneficiarias.add(entidad);
    }

    public void modificar(EntidadBeneficiaria entidad) {
        // la referencia ya está en la lista, se modifica directamente
    }

    public void eliminar(EntidadBeneficiaria entidad) {
        this.entidadesBeneficiarias.remove(entidad);
    }

    public List<EntidadBeneficiaria> obtener() {
        return new ArrayList<>(this.entidadesBeneficiarias);
    }

    public List<EntidadBeneficiaria> getEntidadesBeneficiarias() { return entidadesBeneficiarias; }
    public void setEntidadesBeneficiarias(List<EntidadBeneficiaria> entidadesBeneficiarias) {
        this.entidadesBeneficiarias = entidadesBeneficiarias;
    }
}
