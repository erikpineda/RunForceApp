package com.uth.runforce.model;

import com.google.gson.annotations.SerializedName;

public class EstadisticasResumen {
    @SerializedName("km_totales")
    private String kmTotales;

    @SerializedName("calorias_totales")
    private int caloriasTotales;

    @SerializedName("conteo_carreras")
    private int conteoCarreras;

    public String getKmTotales() {
        return kmTotales;
    }

    public int getCaloriasTotales() {
        return caloriasTotales;
    }

    public int getConteoCarreras() {
        return conteoCarreras;
    }

    public double getKmTotalesAsDouble() {
        if (kmTotales == null) return 0;
        try {
            return Double.parseDouble(kmTotales);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
