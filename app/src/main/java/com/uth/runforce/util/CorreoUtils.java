package com.uth.runforce.util;

public final class CorreoUtils {

    private CorreoUtils() {
    }

    public static String enmascarar(String correo) {
        if (correo == null || !correo.contains("@")) {
            return correo == null ? "" : correo;
        }
        String[] partes = correo.split("@", 2);
        String local = partes[0];
        String dominio = partes[1];
        if (local.length() <= 2) {
            return local.charAt(0) + "••@" + dominio;
        }
        return local.charAt(0) + "••••" + local.charAt(local.length() - 1) + "@" + dominio;
    }
}
