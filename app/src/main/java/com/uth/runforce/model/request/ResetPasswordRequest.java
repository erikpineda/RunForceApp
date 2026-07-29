package com.uth.runforce.model.request;

import com.google.gson.annotations.SerializedName;

public class ResetPasswordRequest {
    private final String correo;
    private final String codigo;

    @SerializedName("nueva_password")
    private final String nuevaPassword;

    public ResetPasswordRequest(String correo, String codigo, String nuevaPassword) {
        this.correo = correo;
        this.codigo = codigo;
        this.nuevaPassword = nuevaPassword;
    }
}
