package com.uth.runforce.network;

import androidx.annotation.NonNull;

import com.uth.runforce.data.TokenManager;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

public class AuthInterceptor implements Interceptor {

    private final TokenManager tokenManager;

    public AuthInterceptor(TokenManager tokenManager) {
        this.tokenManager = tokenManager;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request original = chain.request();
        String path = original.url().encodedPath();

        boolean esPublico = path.contains("/auth/") || path.endsWith("/paises");
        if (esPublico) {
            return chain.proceed(original);
        }

        String token = tokenManager.getAccessToken();
        if (token == null) {
            return chain.proceed(original);
        }

        Request autorizado = original.newBuilder()
                .header("Authorization", "Bearer " + token)
                .build();
        return chain.proceed(autorizado);
    }
}
