package com.uth.runforce.model;

import com.google.gson.annotations.SerializedName;

public class FotoResponse {

    @SerializedName("foto_url")
    private String fotoUrl;

    public String getFotoUrl() {
        return fotoUrl;
    }
}
