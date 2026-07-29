package com.uth.runforce.data.local;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.uth.runforce.model.PuntoRuta;

import java.lang.reflect.Type;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Acceso a las carreras guardadas localmente (Room), siempre offline-first:
 * toda carrera se guarda aquí antes de intentar subirla al backend.
 */
public class CarreraLocalRepository {

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Gson GSON = new Gson();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private final CarreraDao dao;

    public CarreraLocalRepository(Context context) {
        this.dao = AppDatabase.getInstance(context).carreraDao();
    }

    public interface OnGuardadaListener {
        void onGuardada(long localId);
    }

    public void guardarLocal(CarreraLocalEntity entity, OnGuardadaListener listener) {
        EXECUTOR.execute(() -> {
            long id = dao.insertar(entity);
            if (listener != null) {
                MAIN.post(() -> listener.onGuardada(id));
            }
        });
    }

    public interface OnPendientesListener {
        void onPendientes(List<CarreraLocalEntity> pendientes);
    }

    public void obtenerPendientes(OnPendientesListener listener) {
        EXECUTOR.execute(() -> {
            List<CarreraLocalEntity> pendientes = dao.obtenerPendientes();
            MAIN.post(() -> listener.onPendientes(pendientes));
        });
    }

    public void marcarSincronizada(long id, int serverId, int ritmoSegKm, int calorias) {
        EXECUTOR.execute(() -> dao.marcarSincronizada(id, serverId, ritmoSegKm, calorias));
    }

    public static String serializarRuta(List<PuntoRuta> puntos) {
        return GSON.toJson(puntos);
    }

    public static List<PuntoRuta> deserializarRuta(String json) {
        if (json == null || json.trim().isEmpty()) {
            return Collections.emptyList();
        }
        Type tipo = new TypeToken<List<PuntoRuta>>() {
        }.getType();
        List<PuntoRuta> puntos = GSON.fromJson(json, tipo);
        return puntos != null ? puntos : Collections.emptyList();
    }
}
