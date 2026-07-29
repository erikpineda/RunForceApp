package com.uth.runforce.ui.corredores;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.uth.runforce.R;
import com.uth.runforce.data.PaisesCache;
import com.uth.runforce.databinding.FragmentCorredoresBinding;
import com.uth.runforce.model.Corredor;
import com.uth.runforce.model.Pais;
import com.uth.runforce.model.PagedResponse;
import com.uth.runforce.model.Usuario;
import com.uth.runforce.model.request.AmigoRequest;
import com.uth.runforce.network.ApiClient;
import com.uth.runforce.network.ApiErrorParser;
import com.uth.runforce.ui.widget.NotificationBanner;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CorredoresFragment extends Fragment {

    private static final long DEBOUNCE_MS = 400;

    private FragmentCorredoresBinding binding;
    private CorredorAdapter adapter;
    private final Handler debounceHandler = new Handler(Looper.getMainLooper());
    private Runnable busquedaPendiente;

    private String miPaisCodigo;
    private boolean filtrarPorPais = true;
    private String textoBusqueda = "";

    private int paginaActual = 1;
    private boolean hayMasPaginas = true;
    private boolean cargando = false;

    public CorredoresFragment() {
        super(R.layout.fragment_corredores);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentCorredoresBinding.bind(view);

        binding.btnVolver.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());

        adapter = new CorredorAdapter(this::agregarAmigo);
        binding.recyclerCorredores.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerCorredores.setAdapter(adapter);
        binding.recyclerCorredores.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                LinearLayoutManager lm = (LinearLayoutManager) recyclerView.getLayoutManager();
                if (lm == null || cargando || !hayMasPaginas) return;
                int visibleItemCount = lm.getChildCount();
                int totalItemCount = lm.getItemCount();
                int firstVisible = lm.findFirstVisibleItemPosition();
                if ((visibleItemCount + firstVisible) >= totalItemCount - 4) {
                    cargarPagina(paginaActual + 1, false);
                }
            }
        });

        binding.chipMiPais.setSelected(true);
        binding.chipMiPais.setOnClickListener(v -> seleccionarFiltroPais(true));
        binding.chipTodos.setOnClickListener(v -> seleccionarFiltroPais(false));

        binding.inputBuscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                textoBusqueda = s.toString().trim();
                if (busquedaPendiente != null) {
                    debounceHandler.removeCallbacks(busquedaPendiente);
                }
                busquedaPendiente = () -> cargarPagina(1, true);
                debounceHandler.postDelayed(busquedaPendiente, DEBOUNCE_MS);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        cargarUsuarioYAmigos();
    }

    private void cargarUsuarioYAmigos() {
        ApiClient.getApiService(requireContext()).me().enqueue(new Callback<Usuario>() {
            @Override
            public void onResponse(@NonNull Call<Usuario> call, @NonNull Response<Usuario> response) {
                if (binding == null || !isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    miPaisCodigo = response.body().getPais();
                    actualizarNombreChipPais();
                }
                cargarAmigos();
                cargarPagina(1, true);
            }

            @Override
            public void onFailure(@NonNull Call<Usuario> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                cargarAmigos();
                cargarPagina(1, true);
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

    private void cargarAmigos() {
        ApiClient.getApiService(requireContext()).amigos().enqueue(new Callback<List<Corredor>>() {
            @Override
            public void onResponse(@NonNull Call<List<Corredor>> call, @NonNull Response<List<Corredor>> response) {
                if (binding == null || !isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    Set<Integer> ids = new HashSet<>();
                    for (Corredor amigo : response.body()) {
                        ids.add(amigo.getId());
                    }
                    adapter.setAmigoIds(ids);
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Corredor>> call, @NonNull Throwable t) {
                // sin conexión: se asume que ningún corredor visible es amigo todavía
            }
        });
    }

    private void seleccionarFiltroPais(boolean porPais) {
        if (filtrarPorPais == porPais) return;
        filtrarPorPais = porPais;
        binding.chipMiPais.setSelected(porPais);
        binding.chipTodos.setSelected(!porPais);
        binding.chipMiPais.setTextColor(ContextCompat.getColor(requireContext(),
                porPais ? R.color.rf_accent : R.color.rf_dim));
        binding.chipTodos.setTextColor(ContextCompat.getColor(requireContext(),
                !porPais ? R.color.rf_accent : R.color.rf_dim));
        cargarPagina(1, true);
    }

    private void cargarPagina(int pagina, boolean reemplazar) {
        if (cargando) return;
        cargando = true;

        String pais = filtrarPorPais ? miPaisCodigo : null;
        String q = textoBusqueda.isEmpty() ? null : textoBusqueda;

        ApiClient.getApiService(requireContext()).corredores(pais, q, pagina)
                .enqueue(new Callback<PagedResponse<Corredor>>() {
                    @Override
                    public void onResponse(@NonNull Call<PagedResponse<Corredor>> call,
                                            @NonNull Response<PagedResponse<Corredor>> response) {
                        cargando = false;
                        if (binding == null || !isAdded()) return;
                        if (!response.isSuccessful() || response.body() == null) {
                            if (reemplazar) mostrarVacio(true);
                            return;
                        }
                        PagedResponse<Corredor> body = response.body();
                        paginaActual = pagina;
                        hayMasPaginas = body.getNext() != null;
                        List<Corredor> resultados = body.getResults();

                        if (reemplazar) {
                            adapter.reemplazar(resultados != null ? resultados : java.util.Collections.emptyList());
                        } else if (resultados != null) {
                            adapter.agregarPagina(resultados);
                        }
                        mostrarVacio(adapter.isEmpty());
                    }

                    @Override
                    public void onFailure(@NonNull Call<PagedResponse<Corredor>> call, @NonNull Throwable t) {
                        cargando = false;
                        if (!isAdded()) return;
                        NotificationBanner.showError(requireActivity(), ApiErrorParser.networkError());
                    }
                });
    }

    private void mostrarVacio(boolean vacio) {
        binding.textVacio.setVisibility(vacio ? View.VISIBLE : View.GONE);
        binding.recyclerCorredores.setVisibility(vacio ? View.GONE : View.VISIBLE);
    }

    private void agregarAmigo(Corredor corredor, int posicion) {
        ApiClient.getApiService(requireContext()).agregarAmigo(new AmigoRequest(corredor.getId()))
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                        if (!isAdded()) return;
                        if (response.isSuccessful()) {
                            adapter.marcarComoAmigo(posicion);
                            NotificationBanner.showSuccess(requireActivity(),
                                    "Ahora eres amigo de " + corredor.getNombreCompleto() + ".");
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

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (busquedaPendiente != null) {
            debounceHandler.removeCallbacks(busquedaPendiente);
        }
        binding = null;
    }
}
