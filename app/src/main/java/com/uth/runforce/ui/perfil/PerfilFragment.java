package com.uth.runforce.ui.perfil;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;
import com.uth.runforce.R;
import com.uth.runforce.data.PaisesCache;
import com.uth.runforce.databinding.FragmentPerfilBinding;
import com.uth.runforce.model.Carrera;
import com.uth.runforce.model.Corredor;
import com.uth.runforce.model.PagedResponse;
import com.uth.runforce.model.Pais;
import com.uth.runforce.model.Usuario;
import com.uth.runforce.network.ApiClient;
import com.uth.runforce.util.DateUtils;
import com.uth.runforce.util.SesionUtils;
import com.uth.runforce.util.UnidadesUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PerfilFragment extends Fragment {

    private static final int MAX_PAGINAS_CARRERAS = 25;
    private static final double[] METAS_KM = {5, 10, 21.1, 42.2, 100};
    private static final String[] METAS_LABEL = {"5K", "10K", "21K", "42K", "100K"};

    private FragmentPerfilBinding binding;

    public PerfilFragment() {
        super(R.layout.fragment_perfil);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentPerfilBinding.bind(view);

        binding.swipeRefresh.setColorSchemeResources(R.color.rf_accent);
        binding.swipeRefresh.setOnRefreshListener(this::cargarDatos);

        binding.btnEditarPerfil.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_perfil_to_editarPerfil));
        binding.btnEstadisticas.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_perfil_to_estadisticas));
        binding.btnAjustes.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_perfil_to_ajustes));
        binding.btnCerrarSesion.setOnClickListener(v -> SesionUtils.cerrarSesion(this));

        cargarDatos();
    }

    private void cargarDatos() {
        if (binding != null) {
            binding.swipeRefresh.setRefreshing(true);
        }
        cargarUsuario();
        cargarKmYCarreras(1, 0.0);
        cargarAmigos();
    }

    private void cargarUsuario() {
        ApiClient.getApiService(requireContext()).me().enqueue(new Callback<Usuario>() {
            @Override
            public void onResponse(@NonNull Call<Usuario> call, @NonNull Response<Usuario> response) {
                if (binding == null || !isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    mostrarUsuario(response.body());
                }
            }

            @Override
            public void onFailure(@NonNull Call<Usuario> call, @NonNull Throwable t) {
                // sin conexión: se deja el último dato mostrado
            }
        });
    }

    private void mostrarUsuario(Usuario usuario) {
        binding.textNombre.setText(usuario.getNombreCompleto());
        binding.textIniciales.setText(usuario.iniciales());

        String fotoUrl = usuario.getFotoUrl();
        if (!TextUtils.isEmpty(fotoUrl)) {
            binding.imgFoto.setVisibility(View.VISIBLE);
            Glide.with(this).load(ApiClient.urlAbsoluta(fotoUrl)).transform(new CircleCrop()).into(binding.imgFoto);
        } else {
            binding.imgFoto.setVisibility(View.GONE);
        }

        String anio = "";
        java.util.Date creado = DateUtils.parseIso(usuario.getCreadoEn());
        if (creado != null) {
            java.util.Calendar cal = java.util.Calendar.getInstance();
            cal.setTime(creado);
            anio = String.valueOf(cal.get(java.util.Calendar.YEAR));
        }

        Pais pais = PaisesCache.buscarPorCodigo(usuario.getPais());
        String nombrePais = pais != null ? pais.getNombre() : usuario.getPais();
        binding.textPaisFecha.setText(nombrePais + (anio.isEmpty() ? "" : " · se unió en " + anio));

        if (PaisesCache.isEmpty()) {
            cargarPaisesParaNombre(usuario);
        }
    }

    private void cargarPaisesParaNombre(Usuario usuario) {
        ApiClient.getApiService(requireContext()).paises().enqueue(new Callback<List<Pais>>() {
            @Override
            public void onResponse(@NonNull Call<List<Pais>> call, @NonNull Response<List<Pais>> response) {
                if (binding == null || !isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    PaisesCache.set(response.body());
                    mostrarUsuario(usuario);
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Pais>> call, @NonNull Throwable t) {
                // se deja el código de país tal cual si no hay conexión
            }
        });
    }

    private void cargarKmYCarreras(int pagina, double kmAcumulado) {
        ApiClient.getApiService(requireContext()).carreras(pagina, null, null)
                .enqueue(new Callback<PagedResponse<Carrera>>() {
                    @Override
                    public void onResponse(@NonNull Call<PagedResponse<Carrera>> call,
                                            @NonNull Response<PagedResponse<Carrera>> response) {
                        if (binding == null || !isAdded()) return;
                        if (!response.isSuccessful() || response.body() == null) {
                            terminarCargaCarreras();
                            return;
                        }
                        PagedResponse<Carrera> body = response.body();
                        double kmPagina = kmAcumulado;
                        if (body.getResults() != null) {
                            for (Carrera carrera : body.getResults()) {
                                kmPagina += UnidadesUtils.parseKm(carrera.getDistanciaKm());
                            }
                        }
                        int total = body.getCount();
                        if (body.getNext() != null && pagina < MAX_PAGINAS_CARRERAS) {
                            cargarKmYCarreras(pagina + 1, kmPagina);
                        } else {
                            mostrarKmYCarreras(kmPagina, total);
                            terminarCargaCarreras();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<PagedResponse<Carrera>> call, @NonNull Throwable t) {
                        terminarCargaCarreras();
                    }
                });
    }

    private void terminarCargaCarreras() {
        if (binding != null) {
            binding.swipeRefresh.setRefreshing(false);
        }
    }

    private void mostrarKmYCarreras(double kmTotales, int totalCarreras) {
        binding.textKmTotales.setText(UnidadesUtils.formatearNumero(requireContext(), kmTotales, 0));
        binding.textEtiquetaKm.setText(UnidadesUtils.etiquetaCorta(requireContext()) + " TOTALES");
        binding.textCarreras.setText(String.valueOf(totalCarreras));
        construirLogros(kmTotales);
    }

    private void cargarAmigos() {
        ApiClient.getApiService(requireContext()).amigos().enqueue(new Callback<List<Corredor>>() {
            @Override
            public void onResponse(@NonNull Call<List<Corredor>> call, @NonNull Response<List<Corredor>> response) {
                if (binding == null || !isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    binding.textAmigos.setText(String.valueOf(response.body().size()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Corredor>> call, @NonNull Throwable t) {
                // sin conexión: se deja el último valor mostrado
            }
        });
    }

    private void construirLogros(double kmTotales) {
        binding.containerLogros.removeAllViews();

        List<Integer> alcanzadas = new ArrayList<>();
        Integer siguienteBloqueada = null;
        for (int i = 0; i < METAS_KM.length; i++) {
            if (kmTotales >= METAS_KM[i]) {
                alcanzadas.add(i);
            } else if (siguienteBloqueada == null) {
                siguienteBloqueada = i;
            }
        }

        int desde = Math.max(0, alcanzadas.size() - 2);
        int posicion = 0;
        for (int i = desde; i < alcanzadas.size(); i++) {
            int idx = alcanzadas.get(i);
            binding.containerLogros.addView(crearBadge(METAS_LABEL[idx], false, posicion));
            posicion++;
        }
        if (siguienteBloqueada != null) {
            binding.containerLogros.addView(crearBadge(METAS_LABEL[siguienteBloqueada], true, posicion));
        }
    }

    private TextView crearBadge(String label, boolean bloqueada, int posicionEntreAlcanzadas) {
        TextView badge = new TextView(requireContext());
        int size = dp(34);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
        params.setMarginEnd(dp(8));
        badge.setLayoutParams(params);
        badge.setGravity(android.view.Gravity.CENTER);
        badge.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(requireContext(), R.font.barlow_condensed_bold));
        badge.setTextSize(11);

        if (bloqueada) {
            badge.setText("?");
            badge.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.rf_dim));
            badge.setBackgroundResource(R.drawable.bg_icon_circle_surface2);
        } else {
            badge.setText(label);
            badge.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.rf_bg));
            badge.setBackgroundResource(posicionEntreAlcanzadas == 0
                    ? R.drawable.bg_circle_gold
                    : R.drawable.bg_circle_silver);
        }
        return badge;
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
