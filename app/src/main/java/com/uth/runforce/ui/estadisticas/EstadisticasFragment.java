package com.uth.runforce.ui.estadisticas;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.uth.runforce.R;
import com.uth.runforce.databinding.FragmentEstadisticasBinding;
import com.uth.runforce.model.EstadisticasComparativo;
import com.uth.runforce.model.EstadisticasResumen;
import com.uth.runforce.network.ApiClient;
import com.uth.runforce.util.UnidadesUtils;

import java.text.SimpleDateFormat;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EstadisticasFragment extends Fragment {

    private static final int ALTURA_MAXIMA_BARRA_DP = 50;
    private static final int ALTURA_MINIMA_BARRA_DP = 8;

    private FragmentEstadisticasBinding binding;

    public EstadisticasFragment() {
        super(R.layout.fragment_estadisticas);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentEstadisticasBinding.bind(view);

        binding.btnVolver.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());

        String nombreMes = new SimpleDateFormat("MMMM", new Locale("es")).format(new java.util.Date());
        nombreMes = nombreMes.substring(0, 1).toUpperCase(new Locale("es")) + nombreMes.substring(1);
        binding.textTitulo.setText("Estadísticas · " + nombreMes);

        cargarMensual();
        cargarComparativo();
    }

    private void cargarMensual() {
        ApiClient.getApiService(requireContext()).estadisticasMensual(null).enqueue(new Callback<EstadisticasResumen>() {
            @Override
            public void onResponse(@NonNull Call<EstadisticasResumen> call, @NonNull Response<EstadisticasResumen> response) {
                if (binding == null || !isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    mostrarMensual(response.body());
                }
            }

            @Override
            public void onFailure(@NonNull Call<EstadisticasResumen> call, @NonNull Throwable t) {
                // sin conexión: se dejan los valores por defecto
            }
        });
    }

    private void mostrarMensual(EstadisticasResumen resumen) {
        binding.textKmMes.setText(UnidadesUtils.formatear(requireContext(), resumen.getKmTotalesAsDouble(), 1));
        binding.textKcalMes.setText(String.format(Locale.US, "%,d", resumen.getCaloriasTotales()));
        binding.textCarrerasMes.setText(String.valueOf(resumen.getConteoCarreras()));
    }

    private void cargarComparativo() {
        ApiClient.getApiService(requireContext()).estadisticasComparativo()
                .enqueue(new Callback<EstadisticasComparativo>() {
                    @Override
                    public void onResponse(@NonNull Call<EstadisticasComparativo> call,
                                            @NonNull Response<EstadisticasComparativo> response) {
                        if (binding == null || !isAdded()) return;
                        if (response.isSuccessful() && response.body() != null) {
                            mostrarComparativo(response.body());
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<EstadisticasComparativo> call, @NonNull Throwable t) {
                        // sin conexión: se dejan los valores por defecto
                    }
                });
    }

    private void mostrarComparativo(EstadisticasComparativo comparativo) {
        double semanaAnt = comparativo.getSemanaAnterior() != null ? comparativo.getSemanaAnterior().getKmTotalesAsDouble() : 0;
        double semanaAct = comparativo.getSemanaActual() != null ? comparativo.getSemanaActual().getKmTotalesAsDouble() : 0;
        double mesAnt = comparativo.getMesAnterior() != null ? comparativo.getMesAnterior().getKmTotalesAsDouble() : 0;
        double mesAct = comparativo.getMesActual() != null ? comparativo.getMesActual().getKmTotalesAsDouble() : 0;

        binding.labelSemanaAnterior.setText("Ant. " + UnidadesUtils.formatear(requireContext(), semanaAnt, 0));
        binding.labelSemanaActual.setText("Actual " + UnidadesUtils.formatear(requireContext(), semanaAct, 1));
        ajustarAlturaBarra(binding.barSemanaAnterior, semanaAnt, Math.max(semanaAnt, semanaAct));
        ajustarAlturaBarra(binding.barSemanaActual, semanaAct, Math.max(semanaAnt, semanaAct));

        binding.labelMesAnterior.setText("Mes ant. " + UnidadesUtils.formatear(requireContext(), mesAnt, 0));
        binding.labelMesActual.setText("Este mes " + UnidadesUtils.formatear(requireContext(), mesAct, 1));
        ajustarAlturaBarra(binding.barMesAnterior, mesAnt, Math.max(mesAnt, mesAct));
        ajustarAlturaBarra(binding.barMesActual, mesAct, Math.max(mesAnt, mesAct));

        mostrarCambioMes(mesAnt, mesAct);
    }

    private void mostrarCambioMes(double mesAnterior, double mesActual) {
        if (mesAnterior <= 0) {
            binding.chipCambioMes.setText(mesActual > 0 ? "▲ nuevo" : "—");
            return;
        }
        int porcentaje = (int) Math.round(((mesActual - mesAnterior) / mesAnterior) * 100);
        String flecha = porcentaje >= 0 ? "▲" : "▼";
        binding.chipCambioMes.setText(flecha + " " + Math.abs(porcentaje) + "%");
    }

    private void ajustarAlturaBarra(View barra, double valor, double maximo) {
        float fraccion = maximo > 0 ? (float) (valor / maximo) : 0f;
        int alturaDp = ALTURA_MINIMA_BARRA_DP + Math.round((ALTURA_MAXIMA_BARRA_DP - ALTURA_MINIMA_BARRA_DP) * fraccion);
        ViewGroup.LayoutParams params = barra.getLayoutParams();
        params.height = dp(alturaDp);
        barra.setLayoutParams(params);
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
