package com.uth.runforce.model.request;

import com.google.gson.annotations.SerializedName;
import com.uth.runforce.model.PuntoRuta;

import java.util.List;

public class CarreraRequest {
    private final String titulo;

    @SerializedName("distancia_km")
    private final String distanciaKm;

    @SerializedName("duracion_seg")
    private final int duracionSeg;

    @SerializedName("ruta_geojson")
    private final List<PuntoRuta> rutaGeojson;

    @SerializedName("elevacion_m")
    private final Integer elevacionM;

    @SerializedName("iniciada_en")
    private final String iniciadaEn;

    public CarreraRequest(String titulo, String distanciaKm, int duracionSeg,
                           List<PuntoRuta> rutaGeojson, Integer elevacionM, String iniciadaEn) {
        this.titulo = titulo;
        this.distanciaKm = distanciaKm;
        this.duracionSeg = duracionSeg;
        this.rutaGeojson = rutaGeojson;
        this.elevacionM = elevacionM;
        this.iniciadaEn = iniciadaEn;
    }
}
