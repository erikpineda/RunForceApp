package com.uth.runforce.tracking;

import com.uth.runforce.model.PuntoRuta;

import java.util.List;

/** Foto instantánea (inmutable) del estado actual de una carrera en curso. */
public class EstadoTracking {
    public final double distanciaKm;
    public final long duracionSeg;
    public final int caloriasEstimadas;
    public final int ritmoSegKm;
    public final int elevacionGananciaM;
    public final boolean pausado;
    public final List<PuntoRuta> puntos;
    public final String iniciadaEn;

    public EstadoTracking(double distanciaKm, long duracionSeg, int caloriasEstimadas,
                           int ritmoSegKm, int elevacionGananciaM, boolean pausado,
                           List<PuntoRuta> puntos, String iniciadaEn) {
        this.distanciaKm = distanciaKm;
        this.duracionSeg = duracionSeg;
        this.caloriasEstimadas = caloriasEstimadas;
        this.ritmoSegKm = ritmoSegKm;
        this.elevacionGananciaM = elevacionGananciaM;
        this.pausado = pausado;
        this.puntos = puntos;
        this.iniciadaEn = iniciadaEn;
    }
}
