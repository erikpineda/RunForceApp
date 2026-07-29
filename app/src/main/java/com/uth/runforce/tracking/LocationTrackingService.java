package com.uth.runforce.tracking;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.uth.runforce.MainActivity;
import com.uth.runforce.R;
import com.uth.runforce.model.PuntoRuta;
import com.uth.runforce.model.Usuario;
import com.uth.runforce.network.ApiClient;
import com.uth.runforce.util.DateUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Servicio en primer plano que registra la carrera con GPS real
 * (FusedLocationProviderClient): distancia por Haversine entre puntos
 * aceptados, filtrando lecturas poco precisas o saltos imposibles para
 * no inflar el kilometraje con ruido del GPS.
 */
public class LocationTrackingService extends Service {

    private static final String CANAL_ID = "runforce_tracking";
    private static final int NOTIF_ID = 4821;
    private static final double PRECISION_MAXIMA_M = 30;
    private static final double SALTO_MINIMO_M = 2;
    private static final double SALTO_MAXIMO_M = 300;
    private static final double KCAL_POR_KM_KG = 1.036;
    private static final double KCAL_POR_KM_GENERICO = 65;

    private final IBinder binder = new LocalBinder();
    private final List<PuntoRuta> puntos = new CopyOnWriteArrayList<>();

    private FusedLocationProviderClient fusedClient;
    private LocationCallback locationCallback;

    private double distanciaKm = 0;
    private double elevacionGananciaM = 0;
    private boolean pausado = false;
    private long tiempoAcumuladoMs = 0;
    private long marcaInicioTramoMs = 0;
    private Location ultimaUbicacionAceptada;
    private Integer pesoKgUsuario;
    private String iniciadaEn;

    public class LocalBinder extends Binder {
        public LocationTrackingService getService() {
            return LocationTrackingService.this;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        fusedClient = LocationServices.getFusedLocationProviderClient(this);
        crearCanalNotificacion();
        cargarPesoUsuario();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(NOTIF_ID, construirNotificacion());
        if (marcaInicioTramoMs == 0) {
            marcaInicioTramoMs = SystemClock.elapsedRealtime();
            iniciadaEn = DateUtils.formatIso(new Date());
            iniciarActualizacionesUbicacion();
        }
        return START_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    private void iniciarActualizacionesUbicacion() {
        LocationRequest request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000)
                .setMinUpdateIntervalMillis(2000)
                .setMinUpdateDistanceMeters(0)
                .build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult result) {
                Location ubicacion = result.getLastLocation();
                if (ubicacion != null) {
                    procesarUbicacion(ubicacion);
                }
            }
        };

        if (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            stopSelf();
            return;
        }
        fusedClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper());
    }

    private synchronized void procesarUbicacion(Location ubicacion) {
        // mientras está en pausa o la lectura es poco precisa, no se registra
        // como parte de la ruta (evita mostrar/enviar un tramo que no ocurrió)
        if (pausado || ubicacion.getAccuracy() > PRECISION_MAXIMA_M) {
            return;
        }

        String timestamp = DateUtils.formatIso(new Date());
        puntos.add(new PuntoRuta(ubicacion.getLatitude(), ubicacion.getLongitude(), timestamp));

        if (ultimaUbicacionAceptada != null) {
            double metros = distanciaHaversineM(
                    ultimaUbicacionAceptada.getLatitude(), ultimaUbicacionAceptada.getLongitude(),
                    ubicacion.getLatitude(), ubicacion.getLongitude());
            if (metros >= SALTO_MINIMO_M && metros <= SALTO_MAXIMO_M) {
                distanciaKm += metros / 1000.0;
                if (ultimaUbicacionAceptada.hasAltitude() && ubicacion.hasAltitude()) {
                    double deltaAltitud = ubicacion.getAltitude() - ultimaUbicacionAceptada.getAltitude();
                    if (deltaAltitud > 0) {
                        elevacionGananciaM += deltaAltitud;
                    }
                }
                ultimaUbicacionAceptada = ubicacion;
            } else if (metros > SALTO_MAXIMO_M) {
                // salto implausible (rebote de GPS): no suma distancia, pero fija el nuevo punto de referencia
                ultimaUbicacionAceptada = ubicacion;
            }
        } else {
            ultimaUbicacionAceptada = ubicacion;
        }
        actualizarNotificacion();
    }

    public synchronized void pausar() {
        if (pausado) return;
        pausado = true;
        tiempoAcumuladoMs += SystemClock.elapsedRealtime() - marcaInicioTramoMs;
    }

    public synchronized void reanudar() {
        if (!pausado) return;
        pausado = false;
        marcaInicioTramoMs = SystemClock.elapsedRealtime();
    }

    public synchronized EstadoTracking obtenerEstado() {
        long duracionMs = tiempoAcumuladoMs + (pausado ? 0 : SystemClock.elapsedRealtime() - marcaInicioTramoMs);
        long duracionSeg = duracionMs / 1000;
        return construirEstado(duracionSeg);
    }

    public synchronized EstadoTracking detener() {
        if (!pausado) {
            tiempoAcumuladoMs += SystemClock.elapsedRealtime() - marcaInicioTramoMs;
            pausado = true;
        }
        if (locationCallback != null) {
            fusedClient.removeLocationUpdates(locationCallback);
        }
        EstadoTracking estadoFinal = construirEstado(tiempoAcumuladoMs / 1000);
        stopForeground(true);
        stopSelf();
        return estadoFinal;
    }

    private EstadoTracking construirEstado(long duracionSeg) {
        int calorias = calcularCalorias(distanciaKm);
        int ritmoSegKm = distanciaKm > 0.05 ? (int) Math.round(duracionSeg / distanciaKm) : 0;
        return new EstadoTracking(distanciaKm, duracionSeg, calorias, ritmoSegKm,
                (int) Math.round(elevacionGananciaM), pausado, new ArrayList<>(puntos), iniciadaEn);
    }

    private int calcularCalorias(double km) {
        double factor = pesoKgUsuario != null ? pesoKgUsuario * KCAL_POR_KM_KG : KCAL_POR_KM_GENERICO;
        return (int) Math.round(km * factor);
    }

    private void cargarPesoUsuario() {
        ApiClient.getApiService(this).me().enqueue(new Callback<Usuario>() {
            @Override
            public void onResponse(@NonNull Call<Usuario> call, @NonNull Response<Usuario> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getPesoKg() != null) {
                    try {
                        pesoKgUsuario = (int) Math.round(Double.parseDouble(response.body().getPesoKg()));
                    } catch (NumberFormatException ignored) {
                        // sin peso válido, se usa el estimado genérico
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<Usuario> call, @NonNull Throwable t) {
                // sin conexión: se usa el estimado genérico de calorías
            }
        });
    }

    private static double distanciaHaversineM(double lat1, double lng1, double lat2, double lng2) {
        double radioTierraM = 6_371_000.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return radioTierraM * c;
    }

    private void crearCanalNotificacion() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null && manager.getNotificationChannel(CANAL_ID) == null) {
                NotificationChannel canal = new NotificationChannel(
                        CANAL_ID, "Seguimiento de carrera", NotificationManager.IMPORTANCE_LOW);
                canal.setDescription("Muestra el progreso de tu carrera mientras RunForce registra el GPS.");
                manager.createNotificationChannel(canal);
            }
        }
    }

    private Notification construirNotificacion() {
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String texto = String.format(Locale.US, "%.2f km registrados", distanciaKm);

        return new NotificationCompat.Builder(this, CANAL_ID)
                .setContentTitle("RunForce · Carrera en curso")
                .setContentText(texto)
                .setSmallIcon(R.drawable.ic_notif_small)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(pendingIntent)
                .build();
    }

    private void actualizarNotificacion() {
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.notify(NOTIF_ID, construirNotificacion());
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (fusedClient != null && locationCallback != null) {
            fusedClient.removeLocationUpdates(locationCallback);
        }
    }
}
