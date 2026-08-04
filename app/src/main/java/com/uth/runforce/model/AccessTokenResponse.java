package com.uth.runforce.model;

public class AccessTokenResponse {
    private String access;

    /**
     * Presente cuando el backend tiene ROTATE_REFRESH_TOKENS activo (como en
     * RunForce): cada refresh invalida el refresh token usado y entrega uno
     * nuevo, que hay que persistir o el siguiente refresh fallará.
     */
    private String refresh;

    public String getAccess() {
        return access;
    }

    public String getRefresh() {
        return refresh;
    }
}
