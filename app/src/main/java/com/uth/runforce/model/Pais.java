package com.uth.runforce.model;

import java.util.Locale;

public class Pais {
    private int id;
    private String codigo;
    private String nombre;

    public int getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    /**
     * Emoji de bandera calculado a partir del código ISO 3166-1 alpha-2
     * (cada letra se mapea a su símbolo indicador regional Unicode).
     */
    public String getBandera() {
        if (codigo == null || codigo.length() != 2) {
            return "";
        }
        String codigoMayus = codigo.toUpperCase(Locale.US);
        int primero = Character.codePointAt(codigoMayus, 0) - 'A' + 0x1F1E6;
        int segundo = Character.codePointAt(codigoMayus, 1) - 'A' + 0x1F1E6;
        return new String(Character.toChars(primero)) + new String(Character.toChars(segundo));
    }

    @Override
    public String toString() {
        return getBandera() + "  " + nombre;
    }
}
