package com.uth.runforce.util;

import android.content.Context;

import com.uth.runforce.data.Preferencias;

import java.util.Locale;

/**
 * Convierte y formatea distancias según la unidad elegida en Configuración
 * (kilómetros por defecto, o millas). El servidor siempre entrega/recibe km;
 * la conversión es puramente de presentación en el cliente.
 */
public final class UnidadesUtils {

    private static final double KM_A_MI = 0.621371;

    private UnidadesUtils() {
    }

    public static boolean esMillas(Context context) {
        return Preferencias.UNIDAD_MI.equals(Preferencias.unidadDistancia(context));
    }

    public static double convertir(Context context, double km) {
        return esMillas(context) ? km * KM_A_MI : km;
    }

    /** "km" o "mi", para concatenar en un texto en minúscula. */
    public static String etiqueta(Context context) {
        return esMillas(context) ? "mi" : "km";
    }

    /** "KM" o "MI", para etiquetas de stat-box en mayúscula. */
    public static String etiquetaCorta(Context context) {
        return esMillas(context) ? "MI" : "KM";
    }

    /** Ej. "5.10 km" o "3.17 mi". */
    public static String formatear(Context context, double km, int decimales) {
        return String.format(Locale.US, "%." + decimales + "f " + etiqueta(context), convertir(context, km));
    }

    /** Solo el número convertido, sin unidad (para stat-boxes con etiqueta aparte). */
    public static String formatearNumero(Context context, double km, int decimales) {
        return String.format(Locale.US, "%." + decimales + "f", convertir(context, km));
    }

    public static double parseKm(String distanciaKm) {
        try {
            return distanciaKm != null ? Double.parseDouble(distanciaKm) : 0.0;
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }
}
