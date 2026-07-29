package com.uth.runforce.util;

import java.util.Locale;

public final class FormatoUtils {

    private FormatoUtils() {
    }

    /** segundos -> "MM:SS", o "H:MM:SS" si dura una hora o más. */
    public static String formatearDuracion(long segundosTotales) {
        long horas = segundosTotales / 3600;
        long minutos = (segundosTotales % 3600) / 60;
        long segundos = segundosTotales % 60;
        if (horas > 0) {
            return String.format(Locale.US, "%d:%02d:%02d", horas, minutos, segundos);
        }
        return String.format(Locale.US, "%02d:%02d", minutos, segundos);
    }

    /** segundos por kilómetro -> "M'SS\"" (ritmo de carrera). */
    public static String formatearRitmo(int segundosPorKm) {
        if (segundosPorKm <= 0) {
            return "0'00\"";
        }
        long minutos = segundosPorKm / 60;
        long segundos = segundosPorKm % 60;
        return String.format(Locale.US, "%d'%02d\"", minutos, segundos);
    }
}
