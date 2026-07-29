package com.uth.runforce.model;

import com.google.gson.annotations.SerializedName;

public class Notificacion {

    public static final String TIPO_LOGRO = "logro";
    public static final String TIPO_RANKING = "ranking";
    public static final String TIPO_AMISTAD = "amistad";
    public static final String TIPO_INACTIVIDAD = "inactividad";

    private int id;
    private String tipo;
    private String mensaje;
    private boolean leido;

    @SerializedName("creado_en")
    private String creadoEn;

    public int getId() {
        return id;
    }

    public String getTipo() {
        return tipo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public boolean isLeido() {
        return leido;
    }

    public void setLeido(boolean leido) {
        this.leido = leido;
    }

    public String getCreadoEn() {
        return creadoEn;
    }
}
