package com.uth.runforce.network;

import android.content.Context;

import com.uth.runforce.BuildConfig;
import com.uth.runforce.data.TokenManager;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Cliente Retrofit único apuntando a la API de producción de RunForce.
 * Agrega el JWT automáticamente y refresca el access token en 401 (ver
 * {@link AuthInterceptor} y {@link TokenAuthenticator}).
 */
public final class  ApiClient {

    public static final String BASE_URL = "https://runforce.space/api/v1/";

    /** Dominio raíz (sin /api/v1/) — el backend guarda foto_url como ruta relativa (ej. "/media/..."). */
    private static final String SITE_BASE_URL = "https://runforce.space";

    private static volatile ApiService apiService;
    private static AuthEventListener authEventListener;

    private ApiClient() {
    }

    /**
     * El backend persiste `foto_url` como ruta relativa al MEDIA_URL local
     * (ej. "/media/perfiles/1/foto.jpg") en vez de una URL absoluta. Antepone
     * el dominio para que Glide pueda resolverla.
     */
    public static String urlAbsoluta(String posiblementeRelativa) {
        if (posiblementeRelativa == null || posiblementeRelativa.isEmpty()) {
            return posiblementeRelativa;
        }
        if (posiblementeRelativa.startsWith("http://") || posiblementeRelativa.startsWith("https://")) {
            return posiblementeRelativa;
        }
        return posiblementeRelativa.startsWith("/")
                ? SITE_BASE_URL + posiblementeRelativa
                : SITE_BASE_URL + "/" + posiblementeRelativa;
    }

    public static void setAuthEventListener(AuthEventListener listener) {
        authEventListener = listener;
    }

    public static ApiService getApiService(Context context) {
        if (apiService == null) {
            synchronized (ApiClient.class) {
                if (apiService == null) {
                    apiService = buildApiService(context.getApplicationContext());
                }
            }
        }
        return apiService;
    }

    private static ApiService buildApiService(Context appContext) {
        TokenManager tokenManager = TokenManager.getInstance(appContext);

        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(BuildConfig.DEBUG
                ? HttpLoggingInterceptor.Level.BODY
                : HttpLoggingInterceptor.Level.NONE);

        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(new AuthInterceptor(tokenManager))
                .addInterceptor(logging)
                .authenticator(new TokenAuthenticator(tokenManager, () -> {
                    if (authEventListener != null) {
                        authEventListener.onSessionExpired();
                    }
                }))
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        return retrofit.create(ApiService.class);
    }
}
