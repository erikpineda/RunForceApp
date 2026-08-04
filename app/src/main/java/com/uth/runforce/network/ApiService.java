package com.uth.runforce.network;

import com.uth.runforce.model.AccessTokenResponse;
import com.uth.runforce.model.AuthTokens;
import com.uth.runforce.model.CambiarPasswordResponse;
import com.uth.runforce.model.Carrera;
import com.uth.runforce.model.Corredor;
import com.uth.runforce.model.EstadisticasComparativo;
import com.uth.runforce.model.EstadisticasResumen;
import com.uth.runforce.model.FotoResponse;
import com.uth.runforce.model.MensajeResponse;
import com.uth.runforce.model.Notificacion;
import com.uth.runforce.model.PagedResponse;
import com.uth.runforce.model.Pais;
import com.uth.runforce.model.RankingEntrada;
import com.uth.runforce.model.Usuario;
import com.uth.runforce.model.request.AmigoRequest;
import com.uth.runforce.model.request.CambiarPasswordRequest;
import com.uth.runforce.model.request.CarreraRequest;
import com.uth.runforce.model.request.DispositivoRequest;
import com.uth.runforce.model.request.GoogleLoginRequest;
import com.uth.runforce.model.request.LoginRequest;
import com.uth.runforce.model.request.OlvidePasswordRequest;
import com.uth.runforce.model.request.PerfilUpdateRequest;
import com.uth.runforce.model.request.RefreshRequest;
import com.uth.runforce.model.request.RegistroRequest;
import com.uth.runforce.model.request.ResetPasswordRequest;
import com.uth.runforce.model.request.VerificarOtpRequest;

import java.util.List;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    // ---- Autenticación (públicos) ----

    @POST("auth/registro")
    Call<MensajeResponse> registro(@Body RegistroRequest request);

    @POST("auth/verificar-otp")
    Call<AuthTokens> verificarOtp(@Body VerificarOtpRequest request);

    @POST("auth/login")
    Call<AuthTokens> login(@Body LoginRequest request);

    @POST("auth/google")
    Call<AuthTokens> loginGoogle(@Body GoogleLoginRequest request);

    @POST("auth/token/refresh")
    Call<AccessTokenResponse> refreshToken(@Body RefreshRequest request);

    @POST("auth/olvide-password")
    Call<MensajeResponse> olvidePassword(@Body OlvidePasswordRequest request);

    @POST("auth/reset-password")
    Call<MensajeResponse> resetPassword(@Body ResetPasswordRequest request);

    // ---- Común ----

    @GET("paises")
    Call<List<Pais>> paises();

    // ---- Usuario (JWT) ----

    @GET("usuarios/me")
    Call<Usuario> me();

    @PATCH("usuarios/me")
    Call<Usuario> actualizarPerfil(@Body PerfilUpdateRequest request);

    @Multipart
    @POST("usuarios/me/foto")
    Call<FotoResponse> subirFoto(@Part MultipartBody.Part foto);

    @POST("usuarios/me/password")
    Call<CambiarPasswordResponse> cambiarPassword(@Body CambiarPasswordRequest request);

    // ---- Estadísticas (JWT) ----

    @GET("estadisticas/comparativo")
    Call<EstadisticasComparativo> estadisticasComparativo();

    @GET("estadisticas/mensual")
    Call<EstadisticasResumen> estadisticasMensual(@Query("mes") String mes);

    // ---- Carreras (JWT) ----

    @GET("carreras")
    Call<PagedResponse<Carrera>> carreras(@Query("page") Integer page,
                                           @Query("desde") String desde,
                                           @Query("hasta") String hasta);

    @POST("carreras")
    Call<Carrera> crearCarrera(@Body CarreraRequest request);

    @GET("carreras/{id}")
    Call<Carrera> carreraDetalle(@Path("id") int id);

    @DELETE("carreras/{id}")
    Call<Void> eliminarCarrera(@Path("id") int id);

    // ---- Social (JWT) ----

    @GET("corredores")
    Call<PagedResponse<Corredor>> corredores(@Query("pais") String pais,
                                              @Query("q") String q,
                                              @Query("page") Integer page);

    @GET("amigos")
    Call<List<Corredor>> amigos();

    @POST("amigos")
    Call<Void> agregarAmigo(@Body AmigoRequest request);

    @GET("ranking")
    Call<List<RankingEntrada>> ranking(@Query("pais") String pais, @Query("periodo") String periodo,
                                        @Query("desplazamiento") int desplazamiento);

    // ---- Notificaciones (JWT) ----

    @GET("notificaciones")
    Call<PagedResponse<Notificacion>> notificaciones(@Query("page") Integer page);

    @PUT("notificaciones/{id}/leido")
    Call<Notificacion> marcarNotificacionLeida(@Path("id") int id);

    @POST("dispositivos")
    Call<Void> registrarDispositivo(@Body DispositivoRequest request);
}
