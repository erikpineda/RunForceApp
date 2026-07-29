package com.uth.runforce.model.request;

import com.google.gson.annotations.SerializedName;

public class PerfilUpdateRequest {

    @SerializedName("nombre_completo")
    private final String nombreCompleto;

    private final String pais;

    @SerializedName("peso_kg")
    private final String pesoKg;

    public PerfilUpdateRequest(String nombreCompleto, String pais, String pesoKg) {
        this.nombreCompleto = nombreCompleto;
        this.pais = pais;
        this.pesoKg = pesoKg;
    }
}
