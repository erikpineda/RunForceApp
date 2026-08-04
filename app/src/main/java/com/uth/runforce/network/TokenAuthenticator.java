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
 * Cuando el servidor responde 401, intenta refrescar el access token usando el
 * refresh token guardado. Si el refresh falla, limpia la sesión y notifica
 * para forzar logout (ver {@link AuthEventListener}).
 *
 * <p>El backend tiene {@code ROTATE_REFRESH_TOKENS=True} y
 * {@code BLACKLIST_AFTER_ROTATION=True}: cada refresh invalida el refresh
 * token usado y entrega uno nuevo. Por eso {@code refresh} SIEMPRE se
 * persiste junto al access nuevo — guardar solo el access hacía que el
 * primer refresh funcionara pero el segundo (con el refresh ya invalidado)
 * cerrara la sesión.
 *
 * <p>El método completo está sincronizado porque varias pantallas disparan
 * requests en paralelo (Inicio, Perfil, Corredores): si el access expira
 * mientras hay 2-3 requests en vuelo, cada uno dispara su propio 401 y, sin
 * este lock, cada uno intentaría refrescar con el MISMO refresh token al
 * mismo tiempo. Con rotación, solo el primero tendría éxito — los demás
 * fallarían con el refresh ya invalidado y forzarían un logout de una sesión
 * que en realidad seguía siendo válida.
 */
public class TokenAuthenticator implements Authenticator {

    private static final String BEARER_PREFIX = "Bearer ";

    private final TokenManager tokenManager;
    private final AuthEventListener listener;

    public TokenAuthenticator(TokenManager tokenManager, AuthEventListener listener) {
        this.tokenManager = tokenManager;
        this.listener = listener;
    }

    @Nullable
    @Override
    public synchronized Request authenticate(@Nullable Route route, @NonNull Response response) {
        if (responseCount(response) > 2) {
            // ya reintentamos refrescar antes en esta cadena, evita loops
            return null;
        }

        // Mientras esperábamos el lock, puede que OTRO request ya haya
        // refrescado exitosamente (ver el javadoc de la clase). Si el token
        // guardado ya cambió respecto al que usó este request fallido, no
        // hace falta refrescar de nuevo: solo reintenta con el que ya está.
        String tokenDelRequestFallido = extraerAccessToken(response.request());
        String tokenActual = tokenManager.getAccessToken();
        if (tokenActual != null && !tokenActual.equals(tokenDelRequestFallido)) {
            return reintentarCon(response, tokenActual);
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
                String newRefresh = refreshResponse.body().getRefresh();
                if (newRefresh != null && !newRefresh.isEmpty()) {
                    tokenManager.saveTokens(newAccess, newRefresh);
                } else {
                    tokenManager.saveAccessToken(newAccess);
                }
                return reintentarCon(response, newAccess);
            }

            tokenManager.clearTokens();
            notifySessionExpired();
            return null;
        } catch (IOException e) {
            return null;
        }
    }

    private Request reintentarCon(Response response, String accessToken) {
        return response.request().newBuilder()
                .header("Authorization", BEARER_PREFIX + accessToken)
                .build();
    }

    @Nullable
    private String extraerAccessToken(Request request) {
        String header = request.header("Authorization");
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return null;
        }
        return header.substring(BEARER_PREFIX.length());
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
