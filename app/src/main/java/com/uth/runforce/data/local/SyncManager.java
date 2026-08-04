package com.uth.runforce.data.local;

import android.content.Context;

import androidx.annotation.NonNull;

import com.uth.runforce.model.Carrera;
import com.uth.runforce.model.request.CarreraRequest;
import com.uth.runforce.network.ApiClient;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Sube al backend las carreras que quedaron guardadas solo localmente
 * (por falta de internet en su momento). Se llama al recuperar conexión
 * y al abrir Inicio.
 */
public final class SyncManager {

    public interface OnSyncCompleteListener {
        void onSincronizadas(int cantidad);
    }

    private static volatile boolean sincronizando;

    private SyncManager() {
    }

    public static synchronized void sincronizarPendientes(Context context, OnSyncCompleteListener listener) {
        if (sincronizando) {
            return;
        }
        // Se marca ANTES de la consulta a la base de datos (que es async, en otro hilo)
        // y no después de que responda: Resumen de carrera navega a Inicio apenas guarda
        // localmente, y ambas pantallas llaman a este método casi al mismo tiempo. Si el
        // flag se ponía en true solo dentro del callback de obtenerPendientes, las dos
        // llamadas alcanzaban a pasar el chequeo "sincronizando == false" antes de que la
        // primera consulta respondiera, y las dos subían la misma carrera pendiente al
        // backend por separado — de ahí el registro duplicado.
        sincronizando = true;
        Context appContext = context.getApplicationContext();
        CarreraLocalRepository repo = new CarreraLocalRepository(appContext);
        repo.obtenerPendientes(pendientes -> {
            if (pendientes.isEmpty()) {
                sincronizando = false;
                return;
            }
            sincronizarUnaPorUna(appContext, repo, pendientes, 0, 0, listener);
        });
    }

    private static void sincronizarUnaPorUna(Context context, CarreraLocalRepository repo,
                                              List<CarreraLocalEntity> pendientes, int index,
                                              int exitosas, OnSyncCompleteListener listener) {
        if (index >= pendientes.size()) {
            sincronizando = false;
            if (exitosas > 0 && listener != null) {
                listener.onSincronizadas(exitosas);
            }
            return;
        }

        CarreraLocalEntity entity = pendientes.get(index);
        CarreraRequest request = new CarreraRequest(
                entity.titulo,
                entity.distanciaKm,
                entity.duracionSeg,
                CarreraLocalRepository.deserializarRuta(entity.rutaGeojsonJson),
                entity.elevacionM,
                entity.iniciadaEn);

        ApiClient.getApiService(context).crearCarrera(request).enqueue(new Callback<Carrera>() {
            @Override
            public void onResponse(@NonNull Call<Carrera> call, @NonNull Response<Carrera> response) {
                int nuevasExitosas = exitosas;
                if (response.isSuccessful() && response.body() != null) {
                    Carrera creada = response.body();
                    repo.marcarSincronizada(entity.id, creada.getId(), creada.getRitmoSegKm(), creada.getCalorias());
                    nuevasExitosas++;
                }
                sincronizarUnaPorUna(context, repo, pendientes, index + 1, nuevasExitosas, listener);
            }

            @Override
            public void onFailure(@NonNull Call<Carrera> call, @NonNull Throwable t) {
                // seguimos sin conexión o hubo un error de red: paramos y reintentamos más tarde
                sincronizando = false;
                if (exitosas > 0 && listener != null) {
                    listener.onSincronizadas(exitosas);
                }
            }
        });
    }
}
