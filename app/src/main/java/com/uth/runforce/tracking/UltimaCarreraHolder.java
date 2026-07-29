package com.uth.runforce.tracking;

/**
 * Puente en memoria para pasar el resultado de una carrera recién terminada
 * de CarreraActivaFragment a ResumenCarreraFragment sin serializar la ruta
 * completa a través de un Bundle de navegación.
 */
public final class UltimaCarreraHolder {

    private static EstadoTracking estado;

    private UltimaCarreraHolder() {
    }

    public static void set(EstadoTracking valor) {
        estado = valor;
    }

    public static EstadoTracking get() {
        return estado;
    }

    public static void clear() {
        estado = null;
    }
}
