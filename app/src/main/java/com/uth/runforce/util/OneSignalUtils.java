package com.uth.runforce.util;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.activity.result.ActivityResultLauncher;
import androidx.core.content.ContextCompat;

import com.onesignal.OneSignal;
import com.uth.runforce.RunForceApplication;
import com.uth.runforce.model.request.DispositivoRequest;
import com.uth.runforce.network.ApiClient;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Registra el dispositivo para push de OneSignal. Llamar tanto justo después
 * de iniciar sesión/verificar OTP como en cada arranque de la app con sesión
 * activa (el backend hace upsert, no hay problema en llamarlo repetido).
 */
public final class OneSignalUtils {

    private OneSignalUtils() {
    }

    /** Pide el permiso de notificaciones (Android 13+) si hace falta; si no, registra directo. */
    public static void solicitarPermisoYRegistrar(Context context, ActivityResultLauncher<String> permisoLauncher) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            permisoLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            registrarDispositivo(context);
        }
    }

    public static void registrarDispositivo(Context context) {
        if (!RunForceApplication.isOneSignalListo()) {
            return;
        }
        String playerId = OneSignal.getUser().getPushSubscription().getId();
        if (playerId == null || playerId.isEmpty()) {
            return;
        }
        ApiClient.getApiService(context)
                .registrarDispositivo(new DispositivoRequest(playerId, "android"))
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(Call<Void> call, Response<Void> response) {
                        // sin acción: registro en segundo plano, no bloquea el flujo del usuario
                    }

                    @Override
                    public void onFailure(Call<Void> call, Throwable t) {
                        // sin conexión: se reintenta en el próximo arranque de la app
                    }
                });
    }
}
