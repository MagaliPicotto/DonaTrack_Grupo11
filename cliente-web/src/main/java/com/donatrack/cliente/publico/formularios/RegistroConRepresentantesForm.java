package com.donatrack.cliente.publico.formularios;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Base de los registros de organizaciones: razón social, tipo jurídico, rubro, CUIT y representantes. */
public abstract class RegistroConRepresentantesForm extends RegistroBaseForm {

    private String razonSocial;
    private String tipoJuridico;
    private String rubro;
    private String cuit;
    private List<RepresentanteForm> representantes = new ArrayList<>(List.of(new RepresentanteForm()));

    /**
     * Quita las filas vacías (por ejemplo, las que Spring completa cuando llegan índices salteados
     * porque se quitó una fila sin JavaScript) y deja al menos una, para volver a mostrar el formulario
     * con índices correlativos.
     */
    public void compactarRepresentantes() {
        if (representantes == null) {
            representantes = new ArrayList<>();
        }
        representantes.removeIf(r -> Objects.isNull(r) || r.estaVacio());
        if (representantes.isEmpty()) {
            representantes.add(new RepresentanteForm());
        }
    }

    public String getRazonSocial() { return razonSocial; }
    public void setRazonSocial(String razonSocial) { this.razonSocial = razonSocial; }
    public String getTipoJuridico() { return tipoJuridico; }
    public void setTipoJuridico(String tipoJuridico) { this.tipoJuridico = tipoJuridico; }
    public String getRubro() { return rubro; }
    public void setRubro(String rubro) { this.rubro = rubro; }
    public String getCuit() { return cuit; }
    public void setCuit(String cuit) { this.cuit = cuit; }
    public List<RepresentanteForm> getRepresentantes() { return representantes; }
    public void setRepresentantes(List<RepresentanteForm> representantes) { this.representantes = representantes; }

}
