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
     * Parsea fechas ISO 8601 devueltas por el backend. El backend usa
     * USE_TZ=True con TIME_ZONE='America/Tegucigalpa', así que en vez de UTC
     * con 'Z' (ej. "2026-01-15T10:30:00Z") en realidad manda la hora local
     * con desplazamiento (ej. "2026-01-15T10:30:00.734215-06:00", con
     * microsegundos) — se prueban ambas formas, con o sin fracción de
     * segundos y con 'Z' o con desplazamiento numérico.
     */
    public static Date parseIso(String iso) {
        if (iso == null) {
            return null;
        }
        String normalizado = normalizarFraccionSegundos(iso);
        String[] patrones = {
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
        };
        for (String patron : patrones) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(patron, Locale.US);
                if (patron.endsWith("'Z'")) {
                    sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
                }
                return sdf.parse(normalizado);
            } catch (ParseException ignored) {
                // intenta con el siguiente patrón
            }
        }
        return null;
    }

    /**
     * SimpleDateFormat solo entiende fracciones de segundo de exactamente 3
     * dígitos (milisegundos); el backend a veces manda 6 (microsegundos) o
     * ninguno. Se recorta/rellena a 3 dígitos antes de parsear.
     */
    private static String normalizarFraccionSegundos(String iso) {
        int punto = iso.indexOf('.');
        if (punto == -1) {
            return iso;
        }
        int finFraccion = punto + 1;
        while (finFraccion < iso.length() && Character.isDigit(iso.charAt(finFraccion))) {
            finFraccion++;
        }
        String fraccion = (iso.substring(punto + 1, finFraccion) + "000").substring(0, 3);
        return iso.substring(0, punto + 1) + fraccion + iso.substring(finFraccion);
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

    public static String fechaCorta(Date fecha) {
        if (fecha == null) {
            return "";
        }
        return new SimpleDateFormat("d MMM", new Locale("es")).format(fecha);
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
