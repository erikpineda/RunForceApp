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
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HomeFragment extends Fragment {

    private static final double META_SEMANAL_KM_DEFAULT = 25.0;
    private static final int MAX_PAGINAS_RACHA = 10;

    private FragmentHomeBinding binding;
    private Integer ultimaCarreraId;
    private String metaSemanalKmTexto;
    private EstadisticasResumen semanaCache;
    private List<Carrera> carrerasCache;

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
        binding.cardUltimaRuta.setOnClickListener(v -> abrirDetalleUltimaRuta());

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
                    Usuario usuario = response.body();
                    binding.textNombreUsuario.setText(usuario.primerNombre());
                    metaSemanalKmTexto = usuario.getMetaSemanalKm();
                    actualizarMetaSemanal();
                    actualizarRachaSemanal();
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
                            semanaCache = response.body().getSemanaActual();
                            actualizarMetaSemanal();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<EstadisticasComparativo> call, @NonNull Throwable t) {
                        alTerminar.run();
                    }
                });
    }

    private double metaSemanalKmActual() {
        double valor = UnidadesUtils.parseKm(metaSemanalKmTexto);
        return valor > 0 ? valor : META_SEMANAL_KM_DEFAULT;
    }

    private void actualizarMetaSemanal() {
        if (binding == null || semanaCache == null) return;
        double km = semanaCache.getKmTotalesAsDouble();
        double metaKm = metaSemanalKmActual();
        float fraccion = (float) (km / metaKm);
        int porcentaje = Math.round(Math.min(1f, Math.max(0f, fraccion)) * 100);

        binding.ringMetaSemanal.setProgress(fraccion);
        binding.chipPorcentaje.setText(porcentaje + "%");
        binding.textKmSemana.setText(String.format(Locale.US, "%.1f / %.0f %s",
                UnidadesUtils.convertir(requireContext(), km),
                UnidadesUtils.convertir(requireContext(), metaKm),
                UnidadesUtils.etiqueta(requireContext())));
        binding.textKcal.setText(formatearMiles(semanaCache.getCaloriasTotales()));
    }

    private void cargarCarreras(Runnable alTerminar) {
        cargarCarrerasPagina(1, new ArrayList<>(), alTerminar);
    }

    /**
     * "Última ruta" y la racha de días necesitan las carreras ordenadas de la
     * más reciente a la más antigua, y no hay garantía de que el backend las
     * devuelva en ese orden (Progreso ya las ordena manualmente por esto
     * mismo) — por eso se recorren varias páginas y se ordenan acá también,
     * en vez de asumir que la página 1 trae las más recientes primero.
     */
    private void cargarCarrerasPagina(int pagina, List<Carrera> acumulado, Runnable alTerminar) {
        ApiClient.getApiService(requireContext()).carreras(pagina, null, null)
                .enqueue(new Callback<PagedResponse<Carrera>>() {
                    @Override
                    public void onResponse(@NonNull Call<PagedResponse<Carrera>> call,
                                            @NonNull Response<PagedResponse<Carrera>> response) {
                        if (binding == null || !isAdded()) {
                            alTerminar.run();
                            return;
                        }
                        if (!response.isSuccessful() || response.body() == null) {
                            alTerminar.run();
                            mostrarCarreras(acumulado);
                            return;
                        }
                        PagedResponse<Carrera> body = response.body();
                        if (body.getResults() != null) {
                            acumulado.addAll(body.getResults());
                        }
                        if (body.getNext() != null && pagina < MAX_PAGINAS_RACHA) {
                            cargarCarrerasPagina(pagina + 1, acumulado, alTerminar);
                        } else {
                            alTerminar.run();
                            ordenarPorFechaDescendente(acumulado);
                            mostrarCarreras(acumulado);
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<PagedResponse<Carrera>> call, @NonNull Throwable t) {
                        alTerminar.run();
                        mostrarCarreras(acumulado);
                    }
                });
    }

    private void ordenarPorFechaDescendente(List<Carrera> carreras) {
        Collections.sort(carreras, (a, b) -> {
            Date fechaA = DateUtils.parseIso(a.getIniciadaEn());
            Date fechaB = DateUtils.parseIso(b.getIniciadaEn());
            if (fechaA == null || fechaB == null) return 0;
            return fechaB.compareTo(fechaA);
        });
    }

    private void mostrarCarreras(List<Carrera> carreras) {
        carrerasCache = carreras;
        actualizarRachaSemanal();

        if (carreras == null || carreras.isEmpty()) {
            binding.cardUltimaRuta.setVisibility(View.GONE);
            binding.textSinCarreras.setVisibility(View.VISIBLE);
            return;
        }

        Carrera ultima = carreras.get(0);
        Date fecha = DateUtils.parseIso(ultima.getIniciadaEn());
        String titulo = ultima.getTitulo() != null ? ultima.getTitulo() : "Carrera";
        ultimaCarreraId = ultima.getId();

        binding.textUltimaRutaTitulo.setText("Última ruta · " + titulo);
        binding.textUltimaRutaDetalle.setText(
                UnidadesUtils.formatear(requireContext(), UnidadesUtils.parseKm(ultima.getDistanciaKm()), 1)
                        + " · " + DateUtils.fechaCorta(fecha));

        binding.cardUltimaRuta.setVisibility(View.VISIBLE);
        binding.textSinCarreras.setVisibility(View.GONE);
    }

    private void abrirDetalleUltimaRuta() {
        if (ultimaCarreraId == null) return;
        Bundle args = new Bundle();
        args.putInt("carreraId", ultimaCarreraId);
        NavHostFragment.findNavController(this).navigate(R.id.action_home_to_detalleActividad, args);
    }

    private void actualizarRachaSemanal() {
        if (binding == null || carrerasCache == null) return;
        binding.textRacha.setText(String.valueOf(calcularRachaSemanal(carrerasCache, metaSemanalKmActual())));
    }

    /**
     * Racha semanal: cuántas semanas consecutivas (ventanas móviles de 7
     * días) el usuario sumó al menos su meta de kilómetros semanales. La
     * semana en curso no rompe la racha si todavía no llega a la meta —
     * igual que "hoy" no rompía la racha diaria antes de tener actividad.
     */
    private int calcularRachaSemanal(List<Carrera> carreras, double metaKmPorSemana) {
        if (carreras == null || carreras.isEmpty() || metaKmPorSemana <= 0) return 0;

        Calendar finVentana = Calendar.getInstance();
        if (!cumpleMetaEnVentana(carreras, finVentana, metaKmPorSemana)) {
            finVentana.add(Calendar.DAY_OF_MONTH, -7);
        }

        int racha = 0;
        while (cumpleMetaEnVentana(carreras, finVentana, metaKmPorSemana)) {
            racha++;
            finVentana.add(Calendar.DAY_OF_MONTH, -7);
        }
        return racha;
    }

    private boolean cumpleMetaEnVentana(List<Carrera> carreras, Calendar finVentana, double metaKmPorSemana) {
        Calendar inicioVentana = (Calendar) finVentana.clone();
        inicioVentana.add(Calendar.DAY_OF_MONTH, -6);
        String desde = DateUtils.diaLocal(inicioVentana.getTime());
        String hasta = DateUtils.diaLocal(finVentana.getTime());

        double kmVentana = 0;
        for (Carrera carrera : carreras) {
            Date fecha = DateUtils.parseIso(carrera.getIniciadaEn());
            if (fecha == null) continue;
            String dia = DateUtils.diaLocal(fecha);
            if (dia.compareTo(desde) >= 0 && dia.compareTo(hasta) <= 0) {
                kmVentana += UnidadesUtils.parseKm(carrera.getDistanciaKm());
            }
        }
        return kmVentana >= metaKmPorSemana;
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
