package com.uth.runforce.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public final class DateUtils {

    private DateUtils() {
    }

    /**
     * Parsea fechas ISO 8601 en UTC devueltas por el backend, ej. "2026-01-15T10:30:00Z".
     */
    public static Date parseIso(String iso) {
        if (iso == null) {
            return null;
        }
        String[] patrones = {"yyyy-MM-dd'T'HH:mm:ss'Z'", "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"};
        for (String patron : patrones) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(patron, Locale.US);
                sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
                return sdf.parse(iso);
            } catch (ParseException ignored) {
                // intenta con el siguiente patrón
            }
        }
        return null;
    }

    /**
     * Formatea una fecha al mismo ISO 8601 en UTC que espera el backend,
     * ej. "2026-01-15T10:30:00Z".
     */
    public static String formatIso(Date date) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        return sdf.format(date);
    }

    /**
     * Día calendario local (yyyy-MM-dd) para agrupar/comparar fechas sin hora.
     */
    public static String diaLocal(Date date) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        return sdf.format(date);
    }

    public static String tiempoRelativo(Date fecha) {
        if (fecha == null) {
            return "";
        }
        long diffMillis = System.currentTimeMillis() - fecha.getTime();
        long dias = diffMillis / (24L * 60 * 60 * 1000);

        if (diaLocal(fecha).equals(diaLocal(new Date()))) {
            return "hoy";
        }
        Calendar ayer = Calendar.getInstance();
        ayer.add(Calendar.DAY_OF_MONTH, -1);
        if (diaLocal(fecha).equals(diaLocal(ayer.getTime()))) {
            return "ayer";
        }
        if (dias < 0) {
            return "hoy";
        }
        return "hace " + dias + (dias == 1 ? " día" : " días");
    }
}
