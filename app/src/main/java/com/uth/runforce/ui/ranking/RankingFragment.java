package com.uth.runforce.ui.ranking;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.uth.runforce.R;
import com.uth.runforce.data.PaisesCache;
import com.uth.runforce.databinding.FragmentRankingBinding;
import com.uth.runforce.model.Pais;
import com.uth.runforce.model.RankingEntrada;
import com.uth.runforce.model.Usuario;
import com.uth.runforce.network.ApiClient;
import com.uth.runforce.network.ApiErrorParser;
import com.uth.runforce.ui.widget.NotificationBanner;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RankingFragment extends Fragment {

    private FragmentRankingBinding binding;
    private RankingAdapter adapter;

    private int miUsuarioId = -1;
    private String miPaisCodigo;
    private boolean filtrarPorPais = false;

    public RankingFragment() {
        super(R.layout.fragment_ranking);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentRankingBinding.bind(view);

        adapter = new RankingAdapter();
        binding.recyclerRanking.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerRanking.setAdapter(adapter);

        binding.swipeRefresh.setColorSchemeResources(R.color.rf_accent);
        binding.swipeRefresh.setOnRefreshListener(this::cargarRanking);

        binding.chipAmigos.setSelected(true);
        binding.chipAmigos.setOnClickListener(v -> seleccionarFiltro(false));
        binding.chipMiPais.setOnClickListener(v -> seleccionarFiltro(true));

        cargarUsuarioYRanking();
    }

    private void cargarUsuarioYRanking() {
        binding.swipeRefresh.setRefreshing(true);
        ApiClient.getApiService(requireContext()).me().enqueue(new Callback<Usuario>() {
            @Override
            public void onResponse(@NonNull Call<Usuario> call, @NonNull Response<Usuario> response) {
                if (binding == null || !isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    miUsuarioId = response.body().getId();
                    miPaisCodigo = response.body().getPais();
                    actualizarNombreChipPais();
                }
                cargarRanking();
            }

            @Override
            public void onFailure(@NonNull Call<Usuario> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                cargarRanking();
            }
        });
    }

    private void actualizarNombreChipPais() {
        if (binding == null || miPaisCodigo == null) return;
        Pais pais = PaisesCache.buscarPorCodigo(miPaisCodigo);
        if (pais != null) {
            binding.chipMiPais.setText(pais.getNombre());
        } else {
            binding.chipMiPais.setText(miPaisCodigo);
            ApiClient.getApiService(requireContext()).paises().enqueue(new Callback<List<Pais>>() {
                @Override
                public void onResponse(@NonNull Call<List<Pais>> call, @NonNull Response<List<Pais>> response) {
                    if (binding == null || !isAdded()) return;
                    if (response.isSuccessful() && response.body() != null) {
                        PaisesCache.set(response.body());
                        actualizarNombreChipPais();
                    }
                }

                @Override
                public void onFailure(@NonNull Call<List<Pais>> call, @NonNull Throwable t) {
                    // se deja el código como texto del chip si no hay conexión
                }
            });
        }
    }

    private void seleccionarFiltro(boolean porPais) {
        if (filtrarPorPais == porPais) return;
        filtrarPorPais = porPais;
        binding.chipAmigos.setSelected(!porPais);
        binding.chipMiPais.setSelected(porPais);
        binding.chipAmigos.setTextColor(ContextCompat.getColor(requireContext(),
                !porPais ? R.color.rf_accent : R.color.rf_dim));
        binding.chipMiPais.setTextColor(ContextCompat.getColor(requireContext(),
                porPais ? R.color.rf_accent : R.color.rf_dim));
        cargarRanking();
    }

    private void cargarRanking() {
        if (binding != null) {
            binding.swipeRefresh.setRefreshing(true);
        }
        String pais = filtrarPorPais ? miPaisCodigo : null;
        ApiClient.getApiService(requireContext()).ranking(pais, "mes").enqueue(new Callback<List<RankingEntrada>>() {
            @Override
            public void onResponse(@NonNull Call<List<RankingEntrada>> call, @NonNull Response<List<RankingEntrada>> response) {
                if (binding == null || !isAdded()) return;
                binding.swipeRefresh.setRefreshing(false);
                if (response.isSuccessful() && response.body() != null) {
                    adapter.actualizar(response.body(), miUsuarioId);
                    mostrarVacio(adapter.isEmpty());
                } else {
                    NotificationBanner.showError(requireActivity(), ApiErrorParser.parse(response.errorBody()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<RankingEntrada>> call, @NonNull Throwable t) {
                if (binding == null || !isAdded()) return;
                binding.swipeRefresh.setRefreshing(false);
                NotificationBanner.showError(requireActivity(), ApiErrorParser.networkError());
            }
        });
    }

    private void mostrarVacio(boolean vacio) {
        binding.textVacio.setVisibility(vacio ? View.VISIBLE : View.GONE);
        binding.recyclerRanking.setVisibility(vacio ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
