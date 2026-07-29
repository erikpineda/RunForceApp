package com.uth.runforce.ui.notificaciones;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.uth.runforce.R;
import com.uth.runforce.databinding.FragmentNotificacionesBinding;
import com.uth.runforce.model.Notificacion;
import com.uth.runforce.model.PagedResponse;
import com.uth.runforce.network.ApiClient;
import com.uth.runforce.network.ApiErrorParser;
import com.uth.runforce.ui.widget.NotificationBanner;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NotificacionesFragment extends Fragment {

    private FragmentNotificacionesBinding binding;
    private NotificacionAdapter adapter;

    private int paginaActual = 1;
    private boolean hayMasPaginas = true;
    private boolean cargando = false;

    public NotificacionesFragment() {
        super(R.layout.fragment_notificaciones);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentNotificacionesBinding.bind(view);

        binding.btnVolver.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());

        adapter = new NotificacionAdapter(this::alTocarNotificacion);
        binding.recyclerNotificaciones.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerNotificaciones.setAdapter(adapter);
        binding.recyclerNotificaciones.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                LinearLayoutManager lm = (LinearLayoutManager) recyclerView.getLayoutManager();
                if (lm == null || cargando || !hayMasPaginas) return;
                int visibles = lm.getChildCount();
                int total = lm.getItemCount();
                int primerVisible = lm.findFirstVisibleItemPosition();
                if ((visibles + primerVisible) >= total - 4) {
                    cargarPagina(paginaActual + 1, false);
                }
            }
        });

        binding.swipeRefresh.setColorSchemeResources(R.color.rf_accent);
        binding.swipeRefresh.setOnRefreshListener(() -> cargarPagina(1, true));

        cargarPagina(1, true);
    }

    private void cargarPagina(int pagina, boolean reemplazar) {
        if (cargando) return;
        cargando = true;
        if (reemplazar) {
            binding.swipeRefresh.setRefreshing(true);
        }

        ApiClient.getApiService(requireContext()).notificaciones(pagina)
                .enqueue(new Callback<PagedResponse<Notificacion>>() {
                    @Override
                    public void onResponse(@NonNull Call<PagedResponse<Notificacion>> call,
                                            @NonNull Response<PagedResponse<Notificacion>> response) {
                        cargando = false;
                        if (binding == null || !isAdded()) return;
                        binding.swipeRefresh.setRefreshing(false);
                        if (!response.isSuccessful() || response.body() == null) {
                            if (reemplazar) mostrarVacio(true);
                            return;
                        }
                        PagedResponse<Notificacion> body = response.body();
                        paginaActual = pagina;
                        hayMasPaginas = body.getNext() != null;
                        List<Notificacion> resultados = body.getResults();

                        if (reemplazar) {
                            adapter.reemplazar(resultados != null ? resultados : java.util.Collections.emptyList());
                        } else if (resultados != null) {
                            adapter.agregarPagina(resultados);
                        }
                        mostrarVacio(adapter.isEmpty());
                    }

                    @Override
                    public void onFailure(@NonNull Call<PagedResponse<Notificacion>> call, @NonNull Throwable t) {
                        cargando = false;
                        if (binding == null || !isAdded()) return;
                        binding.swipeRefresh.setRefreshing(false);
                        NotificationBanner.showError(requireActivity(), ApiErrorParser.networkError());
                    }
                });
    }

    private void mostrarVacio(boolean vacio) {
        binding.textVacio.setVisibility(vacio ? View.VISIBLE : View.GONE);
        binding.recyclerNotificaciones.setVisibility(vacio ? View.GONE : View.VISIBLE);
    }

    private void alTocarNotificacion(Notificacion notificacion, int posicion) {
        if (notificacion.isLeido()) return;
        adapter.marcarLeida(posicion);
        ApiClient.getApiService(requireContext()).marcarNotificacionLeida(notificacion.getId())
                .enqueue(new Callback<Notificacion>() {
                    @Override
                    public void onResponse(@NonNull Call<Notificacion> call, @NonNull Response<Notificacion> response) {
                        // ya se marcó visualmente como leída de forma optimista
                    }

                    @Override
                    public void onFailure(@NonNull Call<Notificacion> call, @NonNull Throwable t) {
                        // sin conexión: queda marcada localmente, se reconcilia en el próximo refresh
                    }
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
