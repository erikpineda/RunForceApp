package com.uth.runforce.util;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

public final class PermisosUtils {

    private PermisosUtils() {
    }

    /**
     * Todos los permisos que se piden juntos antes de iniciar una carrera:
     * ubicación (obligatoria para el GPS), actividad física y notificaciones
     * (para el servicio en primer plano), estas dos últimas no bloquean el
     * inicio de la carrera si se niegan.
     */
    public static String[] permisosParaCarrera() {
        List<String> permisos = new ArrayList<>();
        permisos.add(Manifest.permission.ACCESS_FINE_LOCATION);
        permisos.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        permisos.add(Manifest.permission.ACTIVITY_RECOGNITION);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permisos.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        return permisos.toArray(new String[0]);
    }

    public static boolean tienePermisoUbicacion(Context context) {
        return estaConcedido(context, Manifest.permission.ACCESS_FINE_LOCATION)
                || estaConcedido(context, Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    private static boolean estaConcedido(Context context, String permiso) {
        return ContextCompat.checkSelfPermission(context, permiso) == PackageManager.PERMISSION_GRANTED;
    }
}
