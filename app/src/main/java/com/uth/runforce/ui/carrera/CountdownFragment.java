package com.uth.runforce.ui.carrera;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.uth.runforce.R;
import com.uth.runforce.databinding.FragmentCountdownBinding;
import com.uth.runforce.ui.widget.NotificationBanner;
import com.uth.runforce.util.PermisosUtils;

import java.util.Map;

public class CountdownFragment extends Fragment {

    private static final long DURACION_MS = 10_000;
    private static final long TICK_MS = 50;

    private FragmentCountdownBinding binding;
    private CountDownTimer countDownTimer;
    private int ultimoSegundoMostrado = -1;

    private final ActivityResultLauncher<String[]> permisosLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), this::onPermisosResultado);

    public CountdownFragment() {
        super(R.layout.fragment_countdown);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentCountdownBinding.bind(view);

        View.OnClickListener volver = v -> cancelarYVolver();
        binding.btnCancelar.setOnClickListener(volver);
        binding.btnCancelarAbajo.setOnClickListener(volver);

        if (PermisosUtils.tienePermisoUbicacion(requireContext())) {
            iniciarCuentaRegresiva();
        } else {
            binding.textEstado.setText("Solicitando permisos de ubicación…");
            permisosLauncher.launch(PermisosUtils.permisosParaCarrera());
        }
    }

    private void onPermisosResultado(Map<String, Boolean> resultados) {
        if (binding == null) return;
        if (PermisosUtils.tienePermisoUbicacion(requireContext())) {
            iniciarCuentaRegresiva();
        } else {
            NotificationBanner.showError(requireActivity(),
                    "RunForce necesita acceso a tu ubicación para registrar la carrera.");
            cancelarYVolver();
        }
    }

    private void iniciarCuentaRegresiva() {
        binding.textEstado.setText("GPS listo. ¡Prepárate!");
        binding.ringCountdown.setProgress(1f);

        countDownTimer = new CountDownTimer(DURACION_MS, TICK_MS) {
            @Override
            public void onTick(long millisRestantes) {
                if (binding == null) return;
                binding.ringCountdown.setProgress(millisRestantes / (float) DURACION_MS);

                int segundo = (int) Math.ceil(millisRestantes / 1000.0);
                if (segundo != ultimoSegundoMostrado && segundo > 0) {
                    ultimoSegundoMostrado = segundo;
                    mostrarNumeroConAnimacion(String.valueOf(segundo));
                }
            }

            @Override
            public void onFinish() {
                if (binding == null) return;
                binding.ringCountdown.setProgress(0f);
                mostrarNumeroConAnimacion("¡YA!");
                binding.textTitulo.setText("¡A correr!");
                binding.textEstado.setText("Registrando tu ruta…");
                binding.getRoot().postDelayed(this::irACarreraActiva, 450);
            }

            private void irACarreraActiva() {
                if (!isAdded()) return;
                NavOptions options = new NavOptions.Builder()
                        .setPopUpTo(R.id.countdownFragment, true)
                        .build();
                NavHostFragment.findNavController(CountdownFragment.this)
                        .navigate(R.id.action_countdown_to_carreraActiva, null, options);
            }
        };
        countDownTimer.start();
    }

    private void mostrarNumeroConAnimacion(String texto) {
        binding.textNumero.setText(texto);
        binding.textNumero.setScaleX(0.6f);
        binding.textNumero.setScaleY(0.6f);
        binding.textNumero.setAlpha(0.4f);
        binding.textNumero.animate()
                .scaleX(1f).scaleY(1f).alpha(1f)
                .setInterpolator(new OvershootInterpolator())
                .setDuration(280)
                .setListener(null)
                .start();
    }

    private void cancelarYVolver() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        if (!isAdded()) return;
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.homeFragment, false)
                .setLaunchSingleTop(true)
                .build();
        NavHostFragment.findNavController(this).navigate(R.id.homeFragment, null, options);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        binding = null;
    }
}
