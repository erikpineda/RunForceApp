package com.uth.runforce.data;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Preferencias locales no sensibles (a diferencia de {@link TokenManager}, que
 * usa almacenamiento cifrado para los tokens JWT).
 */
public final class Preferencias {

    private static final String PREFS_NAME = "runforce_prefs";
    private static final String KEY_NOTIFICACIONES_PUSH = "notificaciones_push_habilitadas";
    private static final String KEY_UNIDAD_DISTANCIA = "unidad_distancia";

    public static final String UNIDAD_KM = "km";
    public static final String UNIDAD_MI = "mi";

    private Preferencias() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static boolean notificacionesPushHabilitadas(Context context) {
        return prefs(context).getBoolean(KEY_NOTIFICACIONES_PUSH, true);
    }

    public static void setNotificacionesPushHabilitadas(Context context, boolean habilitadas) {
        prefs(context).edit().putBoolean(KEY_NOTIFICACIONES_PUSH, habilitadas).apply();
    }

    public static String unidadDistancia(Context context) {
        return prefs(context).getString(KEY_UNIDAD_DISTANCIA, UNIDAD_KM);
    }

    public static void setUnidadDistancia(Context context, String unidad) {
        prefs(context).edit().putString(KEY_UNIDAD_DISTANCIA, unidad).apply();
    }
}
