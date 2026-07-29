package com.uth.runforce.model;

import com.google.gson.annotations.SerializedName;

public class EstadisticasComparativo {
    @SerializedName("semana_actual")
    private EstadisticasResumen semanaActual;

    @SerializedName("semana_anterior")
    private EstadisticasResumen semanaAnterior;

    @SerializedName("mes_actual")
    private EstadisticasResumen mesActual;

    @SerializedName("mes_anterior")
    private EstadisticasResumen mesAnterior;

    public EstadisticasResumen getSemanaActual() {
        return semanaActual;
    }

    public EstadisticasResumen getSemanaAnterior() {
        return semanaAnterior;
    }

    public EstadisticasResumen getMesActual() {
        return mesActual;
    }

    public EstadisticasResumen getMesAnterior() {
        return mesAnterior;
    }
}
