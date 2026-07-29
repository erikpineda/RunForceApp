package com.uth.runforce.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.uth.runforce.data.TokenManager;
import com.uth.runforce.model.AccessTokenResponse;
import com.uth.runforce.model.request.RefreshRequest;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.Authenticator;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.Route;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Cuando el servidor responde 401, intenta refrescar el access token una sola vez
 * usando el refresh token guardado. Si el refresh falla, limpia la sesión y notifica
 * para forzar logout (ver {@link AuthEventListener}).
 */
public class TokenAuthenticator implements Authenticator {

    private final TokenManager tokenManager;
    private final AuthEventListener listener;

    public TokenAuthenticator(TokenManager tokenManager, AuthEventListener listener) {
        this.tokenManager = tokenManager;
        this.listener = listener;
    }

    @Nullable
    @Override
    public Request authenticate(@Nullable Route route, @NonNull Response response) {
        if (responseCount(response) > 1) {
            // ya intentamos refrescar antes en esta cadena, evita loops
            return null;
        }

        String refreshToken = tokenManager.getRefreshToken();
        if (refreshToken == null) {
            notifySessionExpired();
            return null;
        }

        try {
            OkHttpClient plainClient = new OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .build();
            Retrofit plainRetrofit = new Retrofit.Builder()
                    .baseUrl(ApiClient.BASE_URL)
                    .client(plainClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
            ApiService plainService = plainRetrofit.create(ApiService.class);

            retrofit2.Response<AccessTokenResponse> refreshResponse =
                    plainService.refreshToken(new RefreshRequest(refreshToken)).execute();

            if (refreshResponse.isSuccessful() && refreshResponse.body() != null
                    && refreshResponse.body().getAccess() != null) {
                String newAccess = refreshResponse.body().getAccess();
                tokenManager.saveAccessToken(newAccess);
                return response.request().newBuilder()
                        .header("Authorization", "Bearer " + newAccess)
                        .build();
            }

            tokenManager.clearTokens();
            notifySessionExpired();
            return null;
        } catch (IOException e) {
            return null;
        }
    }

    private void notifySessionExpired() {
        if (listener != null) {
            listener.onSessionExpired();
        }
    }

    private int responseCount(Response response) {
        int result = 1;
        Response prior = response.priorResponse();
        while (prior != null) {
            result++;
            prior = prior.priorResponse();
        }
        return result;
    }
}
