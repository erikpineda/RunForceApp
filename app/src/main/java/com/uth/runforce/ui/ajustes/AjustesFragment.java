package com.uth.runforce.ui.ajustes;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.onesignal.OneSignal;
import com.uth.runforce.R;
import com.uth.runforce.RunForceApplication;
import com.uth.runforce.data.Preferencias;
import com.uth.runforce.databinding.FragmentAjustesBinding;
import com.uth.runforce.model.Usuario;
import com.uth.runforce.network.ApiClient;
import com.uth.runforce.ui.widget.NotificationBanner;
import com.uth.runforce.util.OneSignalUtils;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AjustesFragment extends Fragment {

    private static final String[] UNIDADES_LABELS = {"Kilómetros", "Millas"};
    private static final String[] UNIDADES_VALORES = {Preferencias.UNIDAD_KM, Preferencias.UNIDAD_MI};

    private FragmentAjustesBinding binding;
    private boolean pushHabilitado;

    private final ActivityResultLauncher<String> permisoNotificacionesLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> OneSignalUtils.registrarDispositivo(requireContext()));

    public AjustesFragment() {
        super(R.layout.fragment_ajustes);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentAjustesBinding.bind(view);

        binding.btnVolver.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());

        binding.rowCuenta.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_ajustes_to_editarPerfil));

        binding.rowCambiarPassword.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_ajustes_to_cambiarPassword));

        binding.rowIdioma.setOnClickListener(v ->
                NotificationBanner.showInfo(requireActivity(), getString(R.string.proximamente)));

        binding.rowUnidades.setOnClickListener(v -> abrirSelectorUnidad());
        mostrarUnidadActual();

        ocultarCambiarPasswordSiEsGoogle();

        pushHabilitado = Preferencias.notificacionesPushHabilitadas(requireContext());
        actualizarToggle();
        binding.toggleNotificacionesPush.setOnClickListener(v -> alternarPush());
    }

    private void ocultarCambiarPasswordSiEsGoogle() {
        ApiClient.getApiService(requireContext()).me().enqueue(new Callback<Usuario>() {
            @Override
            public void onResponse(@NonNull Call<Usuario> call, @NonNull Response<Usuario> response) {
                if (binding == null || !isAdded()) return;
                if (response.isSuccessful() && response.body() != null
                        && "google".equals(response.body().getProvider())) {
                    binding.rowCambiarPassword.setVisibility(View.GONE);
                }
            }

            @Override
            public void onFailure(@NonNull Call<Usuario> call, @NonNull Throwable t) {
                // sin conexión: se deja visible por defecto
            }
        });
    }

    private void mostrarUnidadActual() {
        boolean esMillas = Preferencias.UNIDAD_MI.equals(Preferencias.unidadDistancia(requireContext()));
        binding.textUnidadDistancia.setText(esMillas ? UNIDADES_LABELS[1] : UNIDADES_LABELS[0]);
    }

    private void abrirSelectorUnidad() {
        String actual = Preferencias.unidadDistancia(requireContext());
        int seleccionado = Preferencias.UNIDAD_MI.equals(actual) ? 1 : 0;

        new AlertDialog.Builder(requireContext())
                .setTitle("Unidades de distancia")
                .setSingleChoiceItems(UNIDADES_LABELS, seleccionado, (dialog, which) -> {
                    Preferencias.setUnidadDistancia(requireContext(), UNIDADES_VALORES[which]);
                    mostrarUnidadActual();
                    dialog.dismiss();
                })
                .setNegativeButton(getString(R.string.cancelar), null)
                .show();
    }

    private void alternarPush() {
        pushHabilitado = !pushHabilitado;
        Preferencias.setNotificacionesPushHabilitadas(requireContext(), pushHabilitado);
        actualizarToggle();

        if (!RunForceApplication.isOneSignalListo()) {
            NotificationBanner.showInfo(requireActivity(),
                    "Falta configurar el App ID de OneSignal en strings.xml para activar el envío real de notificaciones.");
            return;
        }

        if (pushHabilitado) {
            OneSignalUtils.solicitarPermisoYRegistrar(requireContext(), permisoNotificacionesLauncher);
            OneSignal.getUser().getPushSubscription().optIn();
        } else {
            OneSignal.getUser().getPushSubscription().optOut();
        }
    }

    private void actualizarToggle() {
        binding.toggleNotificacionesPush.setBackgroundResource(
                pushHabilitado ? R.drawable.bg_toggle_on : R.drawable.bg_toggle_off);

        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) binding.knobNotificacionesPush.getLayoutParams();
        params.gravity = Gravity.CENTER_VERTICAL | (pushHabilitado ? Gravity.END : Gravity.START);
        binding.knobNotificacionesPush.setLayoutParams(params);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
