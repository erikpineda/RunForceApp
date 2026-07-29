package com.uth.runforce.ui.carrera;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MapStyleOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.uth.runforce.R;
import com.uth.runforce.databinding.FragmentCarreraActivaBinding;
import com.uth.runforce.model.PuntoRuta;
import com.uth.runforce.tracking.EstadoTracking;
import com.uth.runforce.tracking.LocationTrackingService;
import com.uth.runforce.tracking.UltimaCarreraHolder;
import com.uth.runforce.ui.widget.NotificationBanner;
import com.uth.runforce.util.FormatoUtils;
import com.uth.runforce.util.UnidadesUtils;

import java.util.ArrayList;
import java.util.List;

public class CarreraActivaFragment extends Fragment implements OnMapReadyCallback {

    private FragmentCarreraActivaBinding binding;
    private LocationTrackingService service;
    private boolean vinculado = false;
    private GoogleMap googleMap;
    private Polyline polylineActual;
    private boolean primeraCamara = true;
    private boolean pausadoUi = false;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable pollingRunnable = new Runnable() {
        @Override
        public void run() {
            if (service != null && binding != null) {
                actualizarUi(service.obtenerEstado());
            }
            handler.postDelayed(this, 1000);
        }
    };

    private final ServiceConnection conexion = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            service = ((LocationTrackingService.LocalBinder) binder).getService();
            vinculado = true;
            handler.removeCallbacks(pollingRunnable);
            handler.post(pollingRunnable);
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            vinculado = false;
            service = null;
        }
    };

    public CarreraActivaFragment() {
        super(R.layout.fragment_carrera_activa);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentCarreraActivaBinding.bind(view);

        SupportMapFragment mapFragment = (SupportMapFragment)
                getChildFragmentManager().findFragmentById(R.id.mapaCarrera);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        Intent intent = new Intent(requireContext(), LocationTrackingService.class);
        ContextCompat.startForegroundService(requireContext(), intent);
        requireContext().bindService(intent, conexion, Context.BIND_AUTO_CREATE);

        binding.btnPausar.setOnClickListener(v -> togglePausa());
        binding.btnDetener.setOnClickListener(v -> confirmarDetener());
        binding.btnDescartar.setOnClickListener(v -> confirmarDescartar());

        binding.textEtiquetaKm.setText(UnidadesUtils.esMillas(requireContext()) ? "MILLAS" : "KILÓMETROS");
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        try {
            map.setMapStyle(MapStyleOptions.loadRawResourceStyle(requireContext(), R.raw.map_style_dark));
        } catch (Exception ignored) {
            // si el estilo no carga, se usa el mapa por defecto
        }
        map.getUiSettings().setZoomControlsEnabled(false);
        map.getUiSettings().setMyLocationButtonEnabled(false);
        map.getUiSettings().setCompassEnabled(false);
        map.getUiSettings().setMapToolbarEnabled(false);
    }

    private void actualizarUi(EstadoTracking estado) {
        binding.textKm.setText(UnidadesUtils.formatearNumero(requireContext(), estado.distanciaKm, 2));
        binding.textTiempo.setText(FormatoUtils.formatearDuracion(estado.duracionSeg));
        binding.textRitmo.setText(FormatoUtils.formatearRitmo(estado.ritmoSegKm));
        binding.textKcal.setText(String.valueOf(estado.caloriasEstimadas));
        dibujarRuta(estado.puntos);
    }

    private void dibujarRuta(List<PuntoRuta> puntos) {
        if (googleMap == null || puntos.isEmpty()) {
            return;
        }
        List<LatLng> latLngs = new ArrayList<>();
        for (PuntoRuta punto : puntos) {
            latLngs.add(new LatLng(punto.getLat(), punto.getLng()));
        }

        if (polylineActual == null) {
            float anchoPx = 5f * getResources().getDisplayMetrics().density;
            polylineActual = googleMap.addPolyline(new PolylineOptions()
                    .addAll(latLngs)
                    .color(ContextCompat.getColor(requireContext(), R.color.rf_blue))
                    .width(anchoPx));
        } else {
            polylineActual.setPoints(latLngs);
        }

        LatLng ultimo = latLngs.get(latLngs.size() - 1);
        if (primeraCamara) {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(ultimo, 17f));
            primeraCamara = false;
        } else {
            googleMap.animateCamera(CameraUpdateFactory.newLatLng(ultimo));
        }
    }

    private void togglePausa() {
        if (service == null) return;
        if (pausadoUi) {
            service.reanudar();
            pausadoUi = false;
            binding.btnPausar.setText("Pausar");
        } else {
            service.pausar();
            pausadoUi = true;
            binding.btnPausar.setText("Reanudar");
        }
    }

    private void confirmarDetener() {
        new AlertDialog.Builder(requireContext())
                .setTitle("¿Detener carrera?")
                .setMessage("Se guardará tu progreso hasta este punto.")
                .setPositiveButton("Detener", (d, w) -> finalizarCarrera(true))
                .setNegativeButton("Seguir corriendo", null)
                .show();
    }

    private void confirmarDescartar() {
        new AlertDialog.Builder(requireContext())
                .setTitle("¿Descartar esta carrera?")
                .setMessage("Se perderá todo el progreso registrado. Esta acción no se puede deshacer.")
                .setPositiveButton("Descartar", (d, w) -> finalizarCarrera(false))
                .setNegativeButton("Seguir corriendo", null)
                .show();
    }

    private void finalizarCarrera(boolean guardar) {
        if (service == null) return;
        EstadoTracking estadoFinal = service.detener();
        desvincularServicio();
        handler.removeCallbacks(pollingRunnable);

        if (!isAdded()) return;

        if (guardar && estadoFinal.distanciaKm >= 0.01) {
            UltimaCarreraHolder.set(estadoFinal);
            NavOptions options = new NavOptions.Builder()
                    .setPopUpTo(R.id.carreraActivaFragment, true)
                    .build();
            NavHostFragment.findNavController(this)
                    .navigate(R.id.action_carreraActiva_to_resumen, null, options);
        } else {
            if (guardar) {
                NotificationBanner.showInfo(requireActivity(), "La carrera fue muy corta para guardarla.");
            }
            NavOptions options = new NavOptions.Builder()
                    .setPopUpTo(R.id.homeFragment, false)
                    .setLaunchSingleTop(true)
                    .build();
            NavHostFragment.findNavController(this).navigate(R.id.homeFragment, null, options);
        }
    }

    private void desvincularServicio() {
        if (vinculado) {
            requireContext().unbindService(conexion);
            vinculado = false;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacks(pollingRunnable);
        desvincularServicio();
        binding = null;
    }
}
