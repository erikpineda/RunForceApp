package com.uth.runforce.model;

import com.google.gson.annotations.SerializedName;

public class RankingEntrada {

    @SerializedName("usuario_id")
    private int usuarioId;

    @SerializedName("nombre_completo")
    private String nombreCompleto;

    private String pais;

    @SerializedName("km_totales")
    private String kmTotales;

    public int getUsuarioId() {
        return usuarioId;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public String getPais() {
        return pais;
    }

    public String getKmTotales() {
        return kmTotales;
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
