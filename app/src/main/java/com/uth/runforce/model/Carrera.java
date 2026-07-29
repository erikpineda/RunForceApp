package com.uth.runforce.model;

import com.google.gson.annotations.SerializedName;

public class Carrera {
    private int id;
    private String titulo;

    @SerializedName("distancia_km")
    private String distanciaKm;

    @SerializedName("duracion_seg")
    private int duracionSeg;

    @SerializedName("ritmo_seg_km")
    private int ritmoSegKm;

    private int calorias;

    @SerializedName("ruta_geojson")
    private java.util.List<PuntoRuta> rutaGeojson;

    @SerializedName("elevacion_m")
    private Integer elevacionM;

    @SerializedName("iniciada_en")
    private String iniciadaEn;

    @SerializedName("creado_en")
    private String creadoEn;

    public int getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDistanciaKm() {
        return distanciaKm;
    }

    public int getDuracionSeg() {
        return duracionSeg;
    }

    public int getRitmoSegKm() {
        return ritmoSegKm;
    }

    public int getCalorias() {
        return calorias;
    }

    public java.util.List<PuntoRuta> getRutaGeojson() {
        return rutaGeojson;
    }

    public Integer getElevacionM() {
        return elevacionM;
    }

    public String getIniciadaEn() {
        return iniciadaEn;
    }

    public String getCreadoEn() {
        return creadoEn;
    }
}
