package com.uth.runforce.model.request;

public class VerificarOtpRequest {
    private final String correo;
    private final String codigo;

    public VerificarOtpRequest(String correo, String codigo) {
        this.correo = correo;
        this.codigo = codigo;
    }
}
