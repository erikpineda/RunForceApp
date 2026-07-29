package com.uth.runforce.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface CarreraDao {

    @Insert
    long insertar(CarreraLocalEntity entity);

    @Query("SELECT * FROM carreras_locales WHERE sincronizada = 0 ORDER BY id ASC")
    List<CarreraLocalEntity> obtenerPendientes();

    @Query("SELECT COUNT(*) FROM carreras_locales WHERE sincronizada = 0")
    int contarPendientes();

    @Query("UPDATE carreras_locales SET sincronizada = 1, server_id = :serverId, "
            + "ritmo_seg_km = :ritmoSegKm, calorias = :calorias WHERE id = :id")
    void marcarSincronizada(long id, int serverId, int ritmoSegKm, int calorias);

    @Query("SELECT * FROM carreras_locales ORDER BY id DESC LIMIT 1")
    CarreraLocalEntity obtenerUltima();
}
