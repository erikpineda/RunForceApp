package com.uth.runforce.util;

import com.uth.runforce.model.PuntoRuta;

import java.util.ArrayList;
import java.util.List;

/**
 * Calcula el ritmo (segundos por kilómetro) de cada kilómetro completado de una
 * ruta, interpolando el instante exacto en que se cruza cada marca de kilómetro
 * a partir de la distancia acumulada (Haversine) y el timestamp de cada punto GPS.
 */
public final class RitmoPorKmCalculator {

    private RitmoPorKmCalculator() {
    }

    public static List<Integer> calcular(List<PuntoRuta> puntos) {
        List<Integer> ritmos = new ArrayList<>();
        if (puntos == null || puntos.size() < 2) {
            return ritmos;
        }

        List<Double> distanciasAcumM = new ArrayList<>();
        List<Long> tiemposMs = new ArrayList<>();
        distanciasAcumM.add(0.0);
        tiemposMs.add(tiempoMs(puntos.get(0)));

        double acumulado = 0;
        for (int i = 1; i < puntos.size(); i++) {
            PuntoRuta anterior = puntos.get(i - 1);
            PuntoRuta actual = puntos.get(i);
            acumulado += distanciaHaversineM(
                    anterior.getLat(), anterior.getLng(), actual.getLat(), actual.getLng());
            distanciasAcumM.add(acumulado);
            tiemposMs.add(tiempoMs(actual));
        }

        double distanciaTotalM = acumulado;
        int kmCompletos = (int) Math.floor(distanciaTotalM / 1000.0);

        long tiempoKmAnteriorMs = tiemposMs.get(0);
        for (int km = 1; km <= kmCompletos; km++) {
            double metaM = km * 1000.0;
            long tiempoEnMetaMs = interpolarTiempoMs(distanciasAcumM, tiemposMs, metaM);
            long segundos = (tiempoEnMetaMs - tiempoKmAnteriorMs) / 1000;
            ritmos.add((int) Math.max(0, segundos));
            tiempoKmAnteriorMs = tiempoEnMetaMs;
        }
        return ritmos;
    }

    private static long interpolarTiempoMs(List<Double> distanciasAcumM, List<Long> tiemposMs, double metaM) {
        for (int i = 1; i < distanciasAcumM.size(); i++) {
            double previa = distanciasAcumM.get(i - 1);
            double actual = distanciasAcumM.get(i);
            if (actual >= metaM) {
                if (actual == previa) {
                    return tiemposMs.get(i);
                }
                double fraccion = (metaM - previa) / (actual - previa);
                long tiempoPrevio = tiemposMs.get(i - 1);
                long tiempoActual = tiemposMs.get(i);
                return tiempoPrevio + Math.round((tiempoActual - tiempoPrevio) * fraccion);
            }
        }
        return tiemposMs.get(tiemposMs.size() - 1);
    }

    private static long tiempoMs(PuntoRuta punto) {
        java.util.Date fecha = DateUtils.parseIso(punto.getTimestamp());
        return fecha != null ? fecha.getTime() : 0L;
    }

    private static double distanciaHaversineM(double lat1, double lng1, double lat2, double lng2) {
        double radioTierraM = 6_371_000.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return radioTierraM * c;
    }
}
