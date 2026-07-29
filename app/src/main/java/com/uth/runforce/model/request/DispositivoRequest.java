package com.uth.runforce.model.request;

import com.google.gson.annotations.SerializedName;

public class DispositivoRequest {

    @SerializedName("onesignal_player_id")
    private final String onesignalPlayerId;

    private final String plataforma;

    public DispositivoRequest(String onesignalPlayerId, String plataforma) {
        this.onesignalPlayerId = onesignalPlayerId;
        this.plataforma = plataforma;
    }
}
