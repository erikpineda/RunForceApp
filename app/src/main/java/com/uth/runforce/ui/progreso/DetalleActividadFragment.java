package com.uth.runforce.ui.progreso;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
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
import com.uth.runforce.databinding.FragmentDetalleActividadBinding;
import com.uth.runforce.model.Carrera;
import com.uth.runforce.model.PuntoRuta;
import com.uth.runforce.network.ApiClient;
import com.uth.runforce.network.ApiErrorParser;
import com.uth.runforce.ui.widget.NotificationBanner;
import com.uth.runforce.util.DateUtils;
import com.uth.runforce.util.FormatoUtils;
import com.uth.runforce.util.ImagenCarreraGenerator;
import com.uth.runforce.util.RitmoPorKmCalculator;
import com.uth.runforce.util.UnidadesUtils;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DetalleActividadFragment extends Fragment implements OnMapReadyCallback {

    private FragmentDetalleActividadBinding binding;
    private GoogleMap googleMap;
    private Carrera carrera;
    private int carreraId;

    public DetalleActividadFragment() {
        super(R.layout.fragment_detalle_actividad);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentDetalleActividadBinding.bind(view);

        Bundle args = getArguments();
        carreraId = args != null ? args.getInt("carreraId") : -1;

        binding.btnVolver.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        binding.btnEliminar.setOnClickListener(v -> confirmarEliminar());
        binding.btnCompartir.setOnClickListener(v -> compartir());
        ajustarAlturaMapa();

        SupportMapFragment mapFragment = (SupportMapFragment)
                getChildFragmentManager().findFragmentById(R.id.mapaDetalle);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        cargarCarrera();
    }

    private void ajustarAlturaMapa() {
        ViewGroup.LayoutParams params = binding.mapContainer.getLayoutParams();
        params.height = getResources().getDisplayMetrics().heightPixels / 2;
        binding.mapContainer.setLayoutParams(params);
    }

    private void cargarCarrera() {
        if (carreraId < 0) {
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }
        ApiClient.getApiService(requireContext()).carreraDetalle(carreraId).enqueue(new Callback<Carrera>() {
            @Override
            public void onResponse(@NonNull Call<Carrera> call, @NonNull Response<Carrera> response) {
                if (binding == null || !isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    carrera = response.body();
                    mostrarCarrera();
                } else {
                    NotificationBanner.showError(requireActivity(), ApiErrorParser.parse(response.errorBody()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Carrera> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                NotificationBanner.showError(requireActivity(), ApiErrorParser.networkError());
            }
        });
    }

    private void mostrarCarrera() {
        String titulo = carrera.getTitulo() != null ? carrera.getTitulo() : "Carrera";
        java.util.Date fecha = DateUtils.parseIso(carrera.getIniciadaEn());
        String fechaCorta = fecha != null ? new SimpleDateFormat("d MMM", new Locale("es")).format(fecha) : "";
        binding.textTitulo.setText(titulo + (fechaCorta.isEmpty() ? "" : " · " + fechaCorta));

        binding.statKm.textValor.setText(
                UnidadesUtils.formatearNumero(requireContext(), UnidadesUtils.parseKm(carrera.getDistanciaKm()), 2));
        binding.statKm.textEtiqueta.setText(UnidadesUtils.etiquetaCorta(requireContext()));

        binding.statDuracion.textValor.setText(FormatoUtils.formatearDuracion(carrera.getDuracionSeg()));
        binding.statDuracion.textEtiqueta.setText("Duración");

        binding.statRitmo.textValor.setText(FormatoUtils.formatearRitmo(carrera.getRitmoSegKm()));
        binding.statRitmo.textEtiqueta.setText("Ritmo");

        mostrarRitmoPorKm();
        dibujarRuta();
    }

    private void mostrarRitmoPorKm() {
        List<Integer> ritmos = RitmoPorKmCalculator.calcular(carrera.getRutaGeojson());
        binding.containerRitmo.removeAllViews();

        if (ritmos.isEmpty()) {
            binding.containerRitmo.setVisibility(View.GONE);
            binding.textSinRitmo.setVisibility(View.VISIBLE);
            return;
        }
        binding.containerRitmo.setVisibility(View.VISIBLE);
        binding.textSinRitmo.setVisibility(View.GONE);

        int min = Collections.min(ritmos);
        int max = Collections.max(ritmos);
        int indiceMasRapido = ritmos.indexOf(min);
        int alturaMaximaPx = dp(48);

        for (int i = 0; i < ritmos.size(); i++) {
            float fraccionVelocidad = (max == min) ? 1f : 1f - (float) (ritmos.get(i) - min) / (max - min);
            int alturaPx = Math.round(alturaMaximaPx * (0.35f + fraccionVelocidad * 0.65f));

            View barra = new View(requireContext());
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, alturaPx, 1f);
            if (i > 0) {
                params.setMarginStart(dp(5));
            }
            barra.setLayoutParams(params);
            barra.setBackgroundColor(ContextCompat.getColor(requireContext(),
                    i == indiceMasRapido ? R.color.rf_accent : R.color.rf_surface2));
            binding.containerRitmo.addView(barra);
        }
    }

    private void dibujarRuta() {
        if (googleMap == null || carrera == null
                || carrera.getRutaGeojson() == null || carrera.getRutaGeojson().size() < 2) {
            return;
        }
        List<LatLng> latLngs = new ArrayList<>();
        LatLngBounds.Builder bounds = new LatLngBounds.Builder();
        for (PuntoRuta punto : carrera.getRutaGeojson()) {
            LatLng latLng = new LatLng(punto.getLat(), punto.getLng());
            latLngs.add(latLng);
            bounds.include(latLng);
        }
        float anchoPx = 5f * getResources().getDisplayMetrics().density;
        googleMap.clear();
        googleMap.addPolyline(new PolylineOptions()
                .addAll(latLngs)
                .color(ContextCompat.getColor(requireContext(), R.color.rf_accent))
                .width(anchoPx));
        try {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(), paddingEncuadre()));
        } catch (IllegalStateException ignored) {
            // el mapa aún no tenía tamaño suficiente para encuadrar
        }
    }

    /**
     * El padding de newLatLngBounds es en píxeles fijos; con el mapa ya
     * ocupando media pantalla, un valor chico deja la ruta encuadrada
     * demasiado cerca (llega borde a borde). Se calcula como una fracción
     * del tamaño del contenedor para que el zoom por defecto deje margen
     * alrededor de la ruta sin importar el tamaño de pantalla.
     */
    private int paddingEncuadre() {
        int lado = Math.min(binding.mapContainer.getWidth(), binding.mapContainer.getHeight());
        return lado > 0 ? Math.round(lado * 0.18f) : dp(60);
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
        map.setOnMapLoadedCallback(this::dibujarRuta);
    }

    private void confirmarEliminar() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Eliminar carrera")
                .setMessage("¿Seguro que quieres eliminar esta carrera? Esta acción no se puede deshacer.")
                .setNegativeButton(getString(R.string.cancelar), null)
                .setPositiveButton("Eliminar", (dialog, which) -> eliminarCarrera())
                .show();
    }

    private void eliminarCarrera() {
        ApiClient.getApiService(requireContext()).eliminarCarrera(carreraId).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (!isAdded()) return;
                if (response.isSuccessful()) {
                    NotificationBanner.showSuccess(requireActivity(), "Carrera eliminada.");
                    NavHostFragment.findNavController(DetalleActividadFragment.this).popBackStack();
                } else {
                    NotificationBanner.showError(requireActivity(), ApiErrorParser.parse(response.errorBody()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                NotificationBanner.showError(requireActivity(), ApiErrorParser.networkError());
            }
        });
    }

    private void compartir() {
        if (carrera == null) return;
        binding.btnCompartir.setEnabled(false);
        String titulo = carrera.getTitulo() != null ? carrera.getTitulo() : "Mi carrera";
        double distanciaKm = UnidadesUtils.parseKm(carrera.getDistanciaKm());
        Activity activity = requireActivity();

        if (googleMap != null) {
            googleMap.snapshot(mapaBitmap -> generarYCompartir(activity, titulo, distanciaKm, mapaBitmap));
        } else {
            generarYCompartir(activity, titulo, distanciaKm, null);
        }
    }

    private void generarYCompartir(Activity activity, String titulo, double distanciaKm, Bitmap mapaBitmap) {
        new Thread(() -> {
            try {
                File archivo = ImagenCarreraGenerator.generar(
                        requireContext(), titulo, distanciaKm, carrera.getDuracionSeg(),
                        carrera.getRitmoSegKm(), carrera.getCalorias(), carrera.getRutaGeojson(), mapaBitmap);
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (binding != null) binding.btnCompartir.setEnabled(true);
                    lanzarSharesheet(activity, archivo);
                });
            } catch (Exception e) {
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (binding != null) binding.btnCompartir.setEnabled(true);
                    if (isAdded()) {
                        NotificationBanner.showError(activity, "No se pudo generar la imagen para compartir.");
                    }
                });
            }
        }).start();
    }

    private void lanzarSharesheet(Activity activity, File archivo) {
        if (!isAdded()) return;
        Uri uri = FileProvider.getUriForFile(
                requireContext(), requireContext().getPackageName() + ".fileprovider", archivo);
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("image/png");
        intent.putExtra(Intent.EXTRA_STREAM, uri);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(intent, "Compartir carrera"));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
