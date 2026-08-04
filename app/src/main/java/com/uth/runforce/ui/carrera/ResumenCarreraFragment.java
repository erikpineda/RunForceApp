package com.uth.runforce.ui.carrera;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MapStyleOptions;
import com.google.android.gms.maps.model.PolylineOptions;
import com.uth.runforce.R;
import com.uth.runforce.data.local.CarreraLocalEntity;
import com.uth.runforce.data.local.CarreraLocalRepository;
import com.uth.runforce.data.local.SyncManager;
import com.uth.runforce.databinding.FragmentResumenCarreraBinding;
import com.uth.runforce.model.PuntoRuta;
import com.uth.runforce.tracking.EstadoTracking;
import com.uth.runforce.tracking.UltimaCarreraHolder;
import com.uth.runforce.ui.widget.NotificationBanner;
import com.uth.runforce.util.DateUtils;
import com.uth.runforce.util.FormatoUtils;
import com.uth.runforce.util.ImagenCarreraGenerator;
import com.uth.runforce.util.UnidadesUtils;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ResumenCarreraFragment extends Fragment implements OnMapReadyCallback {

    private FragmentResumenCarreraBinding binding;
    private EstadoTracking estado;
    private GoogleMap googleMap;

    public ResumenCarreraFragment() {
        super(R.layout.fragment_resumen_carrera);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentResumenCarreraBinding.bind(view);

        estado = UltimaCarreraHolder.get();
        if (estado == null) {
            volverAHome();
            return;
        }

        SupportMapFragment mapFragment = (SupportMapFragment)
                getChildFragmentManager().findFragmentById(R.id.mapaResumen);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        mostrarEstadisticas();

        binding.btnVolver.setOnClickListener(v -> volverAHome());
        binding.btnGuardar.setOnClickListener(v -> guardarCarrera());
        binding.btnCompartirWhatsapp.setOnClickListener(v -> compartirEnWhatsapp());
    }

    private void mostrarEstadisticas() {
        binding.statKm.textValor.setText(UnidadesUtils.formatearNumero(requireContext(), estado.distanciaKm, 2));
        binding.statKm.textEtiqueta.setText(UnidadesUtils.etiquetaCorta(requireContext()));

        binding.statDuracion.textValor.setText(FormatoUtils.formatearDuracion(estado.duracionSeg));
        binding.statDuracion.textEtiqueta.setText("Duración");

        binding.statRitmo.textValor.setText(FormatoUtils.formatearRitmo(estado.ritmoSegKm));
        binding.statRitmo.textEtiqueta.setText("Ritmo");

        binding.statKcal.textValor.setText(String.valueOf(estado.caloriasEstimadas));
        binding.statKcal.textEtiqueta.setText("Kcal");

        binding.statElevacion.textValor.setText(estado.elevacionGananciaM + "m");
        binding.statElevacion.textEtiqueta.setText("Elevación");
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        try {
            map.setMapStyle(MapStyleOptions.loadRawResourceStyle(requireContext(), R.raw.map_style_dark));
        } catch (Exception ignored) {
            // se usa el mapa por defecto si el estilo falla
        }
        map.getUiSettings().setAllGesturesEnabled(true);
        map.getUiSettings().setZoomControlsEnabled(false);
        // se espera a que el mapa termine de cargar para que tenga un tamaño
        // válido antes de encuadrar la ruta (evita el crash de "map size 0")
        map.setOnMapLoadedCallback(this::dibujarRutaFinal);
    }

    private void dibujarRutaFinal() {
        if (googleMap == null || !isAdded() || estado == null || estado.puntos.size() < 2) {
            return;
        }
        List<LatLng> latLngs = new ArrayList<>();
        LatLngBounds.Builder bounds = new LatLngBounds.Builder();
        for (PuntoRuta punto : estado.puntos) {
            LatLng latLng = new LatLng(punto.getLat(), punto.getLng());
            latLngs.add(latLng);
            bounds.include(latLng);
        }

        float anchoPx = 5f * getResources().getDisplayMetrics().density;
        googleMap.addPolyline(new PolylineOptions()
                .addAll(latLngs)
                .color(ContextCompat.getColor(requireContext(), R.color.rf_accent))
                .width(anchoPx));

        try {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(), paddingEncuadre()));
        } catch (IllegalStateException ignored) {
            // el mapa aún no tenía tamaño suficiente para encuadrar; se deja el zoom por defecto
        }
    }

    /**
     * El padding de newLatLngBounds es en píxeles fijos; un valor chico deja
     * la ruta encuadrada demasiado cerca (llega borde a borde). Se calcula
     * como una fracción del tamaño del contenedor para que el zoom por
     * defecto deje margen alrededor de la ruta sin importar el tamaño de
     * pantalla.
     */
    private int paddingEncuadre() {
        int lado = Math.min(binding.mapContainer.getWidth(), binding.mapContainer.getHeight());
        return lado > 0 ? Math.round(lado * 0.18f) : dp(60);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void volverAHome() {
        if (!isAdded()) return;
        UltimaCarreraHolder.clear();
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.homeFragment, false)
                .setLaunchSingleTop(true)
                .build();
        NavHostFragment.findNavController(this).navigate(R.id.homeFragment, null, options);
    }

    private void guardarCarrera() {
        String titulo = binding.inputTitulo.getText().toString().trim();
        if (TextUtils.isEmpty(titulo)) {
            titulo = "Carrera del " + new SimpleDateFormat("d 'de' MMMM", new Locale("es")).format(new Date());
        }

        CarreraLocalEntity entity = new CarreraLocalEntity();
        entity.titulo = titulo;
        entity.distanciaKm = String.format(Locale.US, "%.3f", estado.distanciaKm);
        entity.duracionSeg = (int) estado.duracionSeg;
        entity.rutaGeojsonJson = CarreraLocalRepository.serializarRuta(estado.puntos);
        entity.elevacionM = estado.elevacionGananciaM;
        entity.iniciadaEn = estado.iniciadaEn != null ? estado.iniciadaEn : "";
        entity.creadoEnLocal = DateUtils.formatIso(new Date());
        entity.calorias = estado.caloriasEstimadas;
        entity.sincronizada = false;

        binding.btnGuardar.setEnabled(false);
        binding.btnGuardar.setText("Guardando…");

        // se captura la Activity porque este fragmento navega a Home apenas
        // se guarda; la confirmación de sincronizado puede llegar después de
        // que este fragmento ya no esté (la Activity sí sigue viva)
        Activity activity = requireActivity();
        Context appContext = requireContext().getApplicationContext();

        CarreraLocalRepository repo = new CarreraLocalRepository(requireContext());
        repo.guardarLocal(entity, localId -> {
            NotificationBanner.showSuccess(activity, "Carrera guardada.");
            SyncManager.sincronizarPendientes(appContext, cantidad -> {
                if (!activity.isFinishing() && !activity.isDestroyed()) {
                    NotificationBanner.showSuccess(activity, "Tu carrera se sincronizó con tu cuenta.");
                }
            });
            volverAHome();
        });
    }

    private void compartirEnWhatsapp() {
        binding.btnCompartirWhatsapp.setEnabled(false);
        String titulo = binding.inputTitulo.getText().toString().trim();
        String tituloFinal = TextUtils.isEmpty(titulo) ? "Mi carrera" : titulo;

        if (googleMap != null) {
            googleMap.snapshot(mapaBitmap -> generarYCompartirWhatsapp(tituloFinal, mapaBitmap));
        } else {
            generarYCompartirWhatsapp(tituloFinal, null);
        }
    }

    private void generarYCompartirWhatsapp(String tituloFinal, Bitmap mapaBitmap) {
        new Thread(() -> {
            try {
                File archivo = ImagenCarreraGenerator.generar(
                        requireContext(), tituloFinal, estado.distanciaKm, estado.duracionSeg,
                        estado.ritmoSegKm, estado.caloriasEstimadas, estado.puntos, mapaBitmap);
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (binding != null) binding.btnCompartirWhatsapp.setEnabled(true);
                    lanzarSharesheet(archivo);
                });
            } catch (Exception e) {
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (binding != null) binding.btnCompartirWhatsapp.setEnabled(true);
                    if (isAdded()) {
                        NotificationBanner.showError(requireActivity(), "No se pudo generar la imagen para compartir.");
                    }
                });
            }
        }).start();
    }

    private void lanzarSharesheet(File archivo) {
        if (!isAdded()) return;
        Uri uri = FileProvider.getUriForFile(
                requireContext(), requireContext().getPackageName() + ".fileprovider", archivo);
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("image/png");
        intent.putExtra(Intent.EXTRA_STREAM, uri);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(intent, "Compartir carrera"));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
