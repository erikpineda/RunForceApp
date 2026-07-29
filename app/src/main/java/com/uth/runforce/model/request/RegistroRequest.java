package com.uth.runforce.model.request;

import com.google.gson.annotations.SerializedName;

public class RegistroRequest {
    @SerializedName("nombre_completo")
    private final String nombreCompleto;

    private final String correo;
    private final String password;
    private final String pais;

    public RegistroRequest(String nombreCompleto, String correo, String password, String pais) {
        this.nombreCompleto = nombreCompleto;
        this.correo = correo;
        this.password = password;
        this.pais = pais;
    }
}
