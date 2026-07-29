package com.uth.runforce.ui.progreso;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.uth.runforce.R;
import com.uth.runforce.databinding.FragmentProgresoBinding;
import com.uth.runforce.model.Carrera;
import com.uth.runforce.model.PagedResponse;
import com.uth.runforce.network.ApiClient;
import com.uth.runforce.network.ApiErrorParser;
import com.uth.runforce.ui.widget.NotificationBanner;
import com.uth.runforce.util.DateUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProgresoFragment extends Fragment {

    private static final int MAX_PAGINAS = 25;

    private FragmentProgresoBinding binding;
    private ProgresoAdapter adapter;
    private String periodoActual = "semana";

    public ProgresoFragment() {
        super(R.layout.fragment_progreso);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentProgresoBinding.bind(view);

        adapter = new ProgresoAdapter(this::abrirDetalle);
        binding.recyclerProgreso.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerProgreso.setAdapter(adapter);

        binding.swipeRefresh.setColorSchemeResources(R.color.rf_accent);
        binding.swipeRefresh.setOnRefreshListener(this::cargarDatos);

        binding.chipSemana.setSelected(true);
        binding.chipSemana.setOnClickListener(v -> seleccionarPeriodo("semana"));
        binding.chipMes.setOnClickListener(v -> seleccionarPeriodo("mes"));
        binding.chipAnio.setOnClickListener(v -> seleccionarPeriodo("anio"));

        cargarDatos();
    }

    private void seleccionarPeriodo(String periodo) {
        if (periodoActual.equals(periodo)) return;
        periodoActual = periodo;

        binding.chipSemana.setSelected("semana".equals(periodo));
        binding.chipMes.setSelected("mes".equals(periodo));
        binding.chipAnio.setSelected("anio".equals(periodo));

        binding.chipSemana.setTextColor(colorChip("semana".equals(periodo)));
        binding.chipMes.setTextColor(colorChip("mes".equals(periodo)));
        binding.chipAnio.setTextColor(colorChip("anio".equals(periodo)));

        cargarDatos();
    }

    private int colorChip(boolean seleccionado) {
        return ContextCompat.getColor(requireContext(), seleccionado ? R.color.rf_accent : R.color.rf_dim);
    }

    private void cargarDatos() {
        binding.swipeRefresh.setRefreshing(true);
        String desde = calcularDesde(periodoActual);
        cargarPagina(1, desde, new ArrayList<>());
    }

    private String calcularDesde(String periodo) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        switch (periodo) {
            case "mes":
                cal.set(Calendar.DAY_OF_MONTH, 1);
                break;
            case "anio":
                cal.set(Calendar.DAY_OF_YEAR, 1);
                break;
            case "semana":
            default:
                int diaSemana = cal.get(Calendar.DAY_OF_WEEK);
                int diasDesdeElLunes = (diaSemana == Calendar.SUNDAY) ? 6 : diaSemana - Calendar.MONDAY;
                cal.add(Calendar.DAY_OF_MONTH, -diasDesdeElLunes);
                break;
        }
        return DateUtils.formatIso(cal.getTime());
    }

    private void cargarPagina(int pagina, String desde, List<Carrera> acumulado) {
        ApiClient.getApiService(requireContext()).carreras(pagina, desde, null)
                .enqueue(new Callback<PagedResponse<Carrera>>() {
                    @Override
                    public void onResponse(@NonNull Call<PagedResponse<Carrera>> call,
                                            @NonNull Response<PagedResponse<Carrera>> response) {
                        if (binding == null || !isAdded()) return;
                        if (!response.isSuccessful() || response.body() == null) {
                            finalizarCarga(acumulado);
                            return;
                        }
                        PagedResponse<Carrera> body = response.body();
                        if (body.getResults() != null) {
                            acumulado.addAll(body.getResults());
                        }
                        if (body.getNext() != null && pagina < MAX_PAGINAS) {
                            cargarPagina(pagina + 1, desde, acumulado);
                        } else {
                            finalizarCarga(acumulado);
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<PagedResponse<Carrera>> call, @NonNull Throwable t) {
                        if (!isAdded()) return;
                        binding.swipeRefresh.setRefreshing(false);
                        NotificationBanner.showError(requireActivity(), ApiErrorParser.networkError());
                    }
                });
    }

    private void finalizarCarga(List<Carrera> carreras) {
        Collections.sort(carreras, (a, b) -> {
            java.util.Date fechaA = DateUtils.parseIso(a.getIniciadaEn());
            java.util.Date fechaB = DateUtils.parseIso(b.getIniciadaEn());
            if (fechaA == null || fechaB == null) return 0;
            return fechaB.compareTo(fechaA);
        });
        adapter.actualizar(carreras);
        binding.textVacio.setVisibility(carreras.isEmpty() ? View.VISIBLE : View.GONE);
        binding.recyclerProgreso.setVisibility(carreras.isEmpty() ? View.GONE : View.VISIBLE);
        binding.swipeRefresh.setRefreshing(false);
    }

    private void abrirDetalle(Carrera carrera) {
        Bundle args = new Bundle();
        args.putInt("carreraId", carrera.getId());
        NavHostFragment.findNavController(this).navigate(R.id.action_progreso_to_detalleActividad, args);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
