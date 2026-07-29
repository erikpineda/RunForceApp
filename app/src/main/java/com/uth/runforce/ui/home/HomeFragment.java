package com.uth.runforce.ui.home;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.uth.runforce.R;
import com.uth.runforce.data.local.SyncManager;
import com.uth.runforce.databinding.FragmentHomeBinding;
import com.uth.runforce.model.Carrera;
import com.uth.runforce.model.EstadisticasComparativo;
import com.uth.runforce.model.EstadisticasResumen;
import com.uth.runforce.model.PagedResponse;
import com.uth.runforce.model.Usuario;
import com.uth.runforce.network.ApiClient;
import com.uth.runforce.ui.widget.NotificationBanner;
import com.uth.runforce.util.DateUtils;
import com.uth.runforce.util.UnidadesUtils;

import java.text.NumberFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HomeFragment extends Fragment {

    private static final double META_SEMANAL_KM = 25.0;

    private FragmentHomeBinding binding;

    public HomeFragment() {
        super(R.layout.fragment_home);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentHomeBinding.bind(view);

        binding.swipeRefresh.setColorSchemeResources(R.color.rf_accent);
        binding.swipeRefresh.setOnRefreshListener(this::cargarDatos);
        binding.btnNotificaciones.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_home_to_notificaciones));
        binding.btnAmigos.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_home_to_corredores));

        cargarDatos();
        sincronizarPendientes();
    }

    private void sincronizarPendientes() {
        SyncManager.sincronizarPendientes(requireContext(), cantidad -> {
            if (!isAdded()) return;
            NotificationBanner.showSuccess(requireActivity(),
                    cantidad == 1
                            ? "Se sincronizó 1 carrera pendiente."
                            : "Se sincronizaron " + cantidad + " carreras pendientes.");
            cargarDatos();
        });
    }

    private void cargarDatos() {
        if (binding == null) return;
        binding.swipeRefresh.setRefreshing(true);

        AtomicInteger pendientes = new AtomicInteger(3);
        Runnable alTerminarUno = () -> {
            if (pendientes.decrementAndGet() == 0 && binding != null) {
                binding.swipeRefresh.setRefreshing(false);
            }
        };

        cargarUsuario(alTerminarUno);
        cargarEstadisticas(alTerminarUno);
        cargarCarreras(alTerminarUno);
    }

    private void cargarUsuario(Runnable alTerminar) {
        ApiClient.getApiService(requireContext()).me().enqueue(new Callback<Usuario>() {
            @Override
            public void onResponse(@NonNull Call<Usuario> call, @NonNull Response<Usuario> response) {
                alTerminar.run();
                if (binding == null || !isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    binding.textNombreUsuario.setText(response.body().primerNombre());
                }
            }

            @Override
            public void onFailure(@NonNull Call<Usuario> call, @NonNull Throwable t) {
                alTerminar.run();
            }
        });
    }

    private void cargarEstadisticas(Runnable alTerminar) {
        ApiClient.getApiService(requireContext()).estadisticasComparativo()
                .enqueue(new Callback<EstadisticasComparativo>() {
                    @Override
                    public void onResponse(@NonNull Call<EstadisticasComparativo> call,
                                            @NonNull Response<EstadisticasComparativo> response) {
                        alTerminar.run();
                        if (binding == null || !isAdded()) return;
                        if (response.isSuccessful() && response.body() != null) {
                            mostrarEstadisticas(response.body().getSemanaActual());
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<EstadisticasComparativo> call, @NonNull Throwable t) {
                        alTerminar.run();
                    }
                });
    }

    private void mostrarEstadisticas(EstadisticasResumen semana) {
        if (semana == null) return;
        double km = semana.getKmTotalesAsDouble();
        float fraccion = (float) (km / META_SEMANAL_KM);
        int porcentaje = Math.round(Math.min(1f, Math.max(0f, fraccion)) * 100);

        binding.ringMetaSemanal.setProgress(fraccion);
        binding.chipPorcentaje.setText(porcentaje + "%");
        binding.textKmSemana.setText(String.format(Locale.US, "%.1f / %.0f %s",
                UnidadesUtils.convertir(requireContext(), km),
                UnidadesUtils.convertir(requireContext(), META_SEMANAL_KM),
                UnidadesUtils.etiqueta(requireContext())));
        binding.textKcal.setText(formatearMiles(semana.getCaloriasTotales()));
    }

    private void cargarCarreras(Runnable alTerminar) {
        ApiClient.getApiService(requireContext()).carreras(1, null, null).enqueue(new Callback<PagedResponse<Carrera>>() {
            @Override
            public void onResponse(@NonNull Call<PagedResponse<Carrera>> call,
                                    @NonNull Response<PagedResponse<Carrera>> response) {
                alTerminar.run();
                if (binding == null || !isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    mostrarCarreras(response.body().getResults());
                }
            }

            @Override
            public void onFailure(@NonNull Call<PagedResponse<Carrera>> call, @NonNull Throwable t) {
                alTerminar.run();
            }
        });
    }

    private void mostrarCarreras(List<Carrera> carreras) {
        binding.textRacha.setText(String.valueOf(calcularRacha(carreras)));

        if (carreras == null || carreras.isEmpty()) {
            binding.cardUltimaRuta.setVisibility(View.GONE);
            binding.textSinCarreras.setVisibility(View.VISIBLE);
            return;
        }

        Carrera ultima = carreras.get(0);
        Date fecha = DateUtils.parseIso(ultima.getIniciadaEn());
        String titulo = ultima.getTitulo() != null ? ultima.getTitulo() : "Carrera";

        binding.textUltimaRutaTitulo.setText("Última ruta · " + titulo);
        binding.textUltimaRutaDetalle.setText(
                UnidadesUtils.formatear(requireContext(), UnidadesUtils.parseKm(ultima.getDistanciaKm()), 1)
                        + " · " + DateUtils.tiempoRelativo(fecha));

        binding.cardUltimaRuta.setVisibility(View.VISIBLE);
        binding.textSinCarreras.setVisibility(View.GONE);
    }

    private int calcularRacha(List<Carrera> carreras) {
        if (carreras == null || carreras.isEmpty()) return 0;

        Set<String> diasConCarrera = new HashSet<>();
        for (Carrera carrera : carreras) {
            Date fecha = DateUtils.parseIso(carrera.getIniciadaEn());
            if (fecha != null) {
                diasConCarrera.add(DateUtils.diaLocal(fecha));
            }
        }

        Calendar cursor = Calendar.getInstance();
        if (!diasConCarrera.contains(DateUtils.diaLocal(cursor.getTime()))) {
            cursor.add(Calendar.DAY_OF_MONTH, -1);
        }

        int racha = 0;
        while (diasConCarrera.contains(DateUtils.diaLocal(cursor.getTime()))) {
            racha++;
            cursor.add(Calendar.DAY_OF_MONTH, -1);
        }
        return racha;
    }

    private String formatearMiles(int valor) {
        return NumberFormat.getIntegerInstance(Locale.US).format(valor);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
