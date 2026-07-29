package com.uth.runforce.model.request;

import com.google.gson.annotations.SerializedName;

public class AmigoRequest {

    @SerializedName("amigo_id")
    private final int amigoId;

    public AmigoRequest(int amigoId) {
        this.amigoId = amigoId;
    }
}
