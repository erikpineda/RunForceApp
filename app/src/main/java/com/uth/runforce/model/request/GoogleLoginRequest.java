package com.uth.runforce.model.request;

import com.google.gson.annotations.SerializedName;

public class GoogleLoginRequest {
    @SerializedName("id_token")
    private final String idToken;

    public GoogleLoginRequest(String idToken) {
        this.idToken = idToken;
    }
}
