package com.uth.runforce.model.request;

import com.google.gson.annotations.SerializedName;

public class PerfilUpdateRequest {

    @SerializedName("nombre_completo")
    private final String nombreCompleto;

    private final String pais;

    @SerializedName("peso_kg")
    private final String pesoKg;

    @SerializedName("meta_semanal_km")
    private final String metaSemanalKm;

    public PerfilUpdateRequest(String nombreCompleto, String pais, String pesoKg, String metaSemanalKm) {
        this.nombreCompleto = nombreCompleto;
        this.pais = pais;
        this.pesoKg = pesoKg;
        this.metaSemanalKm = metaSemanalKm;
    }
}
