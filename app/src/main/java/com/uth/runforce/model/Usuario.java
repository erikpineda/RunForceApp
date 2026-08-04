package com.uth.runforce.model;

import com.google.gson.annotations.SerializedName;

public class Usuario {
    private int id;

    @SerializedName("nombre_completo")
    private String nombreCompleto;

    private String correo;
    private String pais;

    @SerializedName("foto_url")
    private String fotoUrl;

    @SerializedName("peso_kg")
    private String pesoKg;

    @SerializedName("meta_semanal_km")
    private String metaSemanalKm;

    private String provider;
    private String estado;

    @SerializedName("creado_en")
    private String creadoEn;

    public int getId() {
        return id;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public String getCorreo() {
        return correo;
    }

    public String getPais() {
        return pais;
    }

    public String getFotoUrl() {
        return fotoUrl;
    }

    public String getPesoKg() {
        return pesoKg;
    }

    public String getMetaSemanalKm() {
        return metaSemanalKm;
    }

    public String getProvider() {
        return provider;
    }

    public String getEstado() {
        return estado;
    }

    public String getCreadoEn() {
        return creadoEn;
    }

    public String primerNombre() {
        if (nombreCompleto == null || nombreCompleto.trim().isEmpty()) {
            return "";
        }
        String[] partes = nombreCompleto.trim().split("\\s+");
        return partes[0];
    }

    public String iniciales() {
        if (nombreCompleto == null || nombreCompleto.trim().isEmpty()) {
            return "?";
        }
        String[] partes = nombreCompleto.trim().split("\\s+");
        if (partes.length == 1) {
            return partes[0].substring(0, Math.min(2, partes[0].length())).toUpperCase();
        }
        return ("" + partes[0].charAt(0) + partes[partes.length - 1].charAt(0)).toUpperCase();
    }
}
