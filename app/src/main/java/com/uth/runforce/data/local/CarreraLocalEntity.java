package com.uth.runforce.data.local;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Copia local de una carrera (Room). Toda carrera se guarda aquí primero
 * (offline-first); "sincronizada" indica si ya se subió al backend.
 */
@Entity(tableName = "carreras_locales")
public class CarreraLocalEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "server_id")
    public Integer serverId;

    @NonNull
    public String titulo = "";

    @ColumnInfo(name = "distancia_km")
    @NonNull
    public String distanciaKm = "0";

    @ColumnInfo(name = "duracion_seg")
    public int duracionSeg;

    @ColumnInfo(name = "ritmo_seg_km")
    public Integer ritmoSegKm;

    public Integer calorias;

    @ColumnInfo(name = "ruta_geojson_json")
    @NonNull
    public String rutaGeojsonJson = "[]";

    @ColumnInfo(name = "elevacion_m")
    public Integer elevacionM;

    @ColumnInfo(name = "iniciada_en")
    @NonNull
    public String iniciadaEn = "";

    @ColumnInfo(name = "creado_en_local")
    @NonNull
    public String creadoEnLocal = "";

    public boolean sincronizada;
}
