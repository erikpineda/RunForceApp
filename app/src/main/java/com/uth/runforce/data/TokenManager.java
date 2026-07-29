package com.uth.runforce.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

public class TokenManager {

    private static final String PREFS_NAME = "runforce_secure_prefs";
    private static final String KEY_ACCESS = "access_token";
    private static final String KEY_REFRESH = "refresh_token";

    private static volatile TokenManager instance;

    private final SharedPreferences prefs;

    private TokenManager(Context appContext) {
        try {
            MasterKey masterKey = new MasterKey.Builder(appContext)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            prefs = EncryptedSharedPreferences.create(
                    appContext,
                    PREFS_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (GeneralSecurityException | IOException e) {
            throw new IllegalStateException("No se pudo inicializar el almacenamiento seguro de tokens", e);
        }
    }

    public static TokenManager getInstance(Context context) {
        if (instance == null) {
            synchronized (TokenManager.class) {
                if (instance == null) {
                    instance = new TokenManager(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    public synchronized void saveTokens(String access, String refresh) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_ACCESS, access);
        editor.putString(KEY_REFRESH, refresh);
        editor.apply();
    }

    public synchronized void saveAccessToken(String access) {
        prefs.edit().putString(KEY_ACCESS, access).apply();
    }

    public synchronized String getAccessToken() {
        return prefs.getString(KEY_ACCESS, null);
    }

    public synchronized String getRefreshToken() {
        return prefs.getString(KEY_REFRESH, null);
    }

    public synchronized boolean hasSession() {
        return getAccessToken() != null && getRefreshToken() != null;
    }

    public synchronized void clearTokens() {
        prefs.edit().clear().apply();
    }
}
