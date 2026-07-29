package com.uth.runforce.ui.auth;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.uth.runforce.R;
import com.uth.runforce.databinding.FragmentResetPasswordBinding;
import com.uth.runforce.model.MensajeResponse;
import com.uth.runforce.model.request.OlvidePasswordRequest;
import com.uth.runforce.model.request.ResetPasswordRequest;
import com.uth.runforce.network.ApiClient;
import com.uth.runforce.network.ApiErrorParser;
import com.uth.runforce.ui.widget.NotificationBanner;
import com.uth.runforce.util.CorreoUtils;
import com.uth.runforce.util.OtpInputHelper;
import com.uth.runforce.util.PasswordToggleHelper;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ResetPasswordFragment extends Fragment {

    private static final long DURACION_ESPERA_MS = 60_000;

    private FragmentResetPasswordBinding binding;
    private String correo;
    private EditText[] boxes;
    private CountDownTimer countDownTimer;
    private boolean reenviando;

    public ResetPasswordFragment() {
        super(R.layout.fragment_reset_password);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentResetPasswordBinding.bind(view);

        correo = getArguments() != null ? getArguments().getString("correo") : null;
        boxes = new EditText[]{binding.otpBox0, binding.otpBox1, binding.otpBox2,
                binding.otpBox3, binding.otpBox4, binding.otpBox5};

        binding.textCorreoEnmascarado.setText("Código enviado a " + CorreoUtils.enmascarar(correo));

        OtpInputHelper.attach(boxes, (codigo, completo) -> {
            // el botón de cambiar contraseña valida todo junto al enviar
        });

        iniciarCuentaRegresiva();

        binding.btnCambiarPassword.setOnClickListener(v -> intentarCambiarPassword());

        PasswordToggleHelper.attach(binding.inputPassword, binding.btnTogglePassword);
        PasswordToggleHelper.attach(binding.inputPasswordConfirm, binding.btnTogglePasswordConfirm);
    }

    private void iniciarCuentaRegresiva() {
        binding.textReenviar.setClickable(false);
        binding.textReenviar.setOnClickListener(null);
        binding.textReenviar.setTextColor(ContextCompat.getColor(requireContext(), R.color.rf_dim));

        countDownTimer = new CountDownTimer(DURACION_ESPERA_MS, 1000) {
            @Override
            public void onTick(long millisRestantes) {
                if (binding == null) return;
                long segundos = millisRestantes / 1000;
                binding.textReenviar.setText(String.format(
                        "Reenviar código en %02d:%02d", segundos / 60, segundos % 60));
            }

            @Override
            public void onFinish() {
                if (binding == null) return;
                habilitarReenvio();
            }
        };
        countDownTimer.start();
    }

    private void habilitarReenvio() {
        binding.textReenviar.setText("Reenviar código");
        binding.textReenviar.setTextColor(ContextCompat.getColor(requireContext(), R.color.rf_accent));
        binding.textReenviar.setClickable(true);
        binding.textReenviar.setOnClickListener(v -> reenviarCodigo());
    }

    private void reenviarCodigo() {
        if (correo == null || reenviando) return;

        reenviando = true;
        binding.textReenviar.setClickable(false);
        binding.textReenviar.setText("Enviando…");

        ApiClient.getApiService(requireContext()).olvidePassword(new OlvidePasswordRequest(correo))
                .enqueue(new Callback<MensajeResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<MensajeResponse> call, @NonNull Response<MensajeResponse> response) {
                        reenviando = false;
                        if (!isAdded()) return;
                        if (response.isSuccessful()) {
                            OtpInputHelper.limpiar(boxes);
                            NotificationBanner.showSuccess(requireActivity(),
                                    "Enviamos un nuevo código. Revisa tu correo o la carpeta de spam.");
                            iniciarCuentaRegresiva();
                        } else {
                            NotificationBanner.showError(requireActivity(), ApiErrorParser.parse(response.errorBody()));
                            habilitarReenvio();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<MensajeResponse> call, @NonNull Throwable t) {
                        reenviando = false;
                        if (!isAdded()) return;
                        NotificationBanner.showError(requireActivity(), ApiErrorParser.networkError());
                        habilitarReenvio();
                    }
                });
    }

    private void intentarCambiarPassword() {
        String codigo = OtpInputHelper.obtenerCodigo(boxes);
        String password = binding.inputPassword.getText().toString();
        String passwordConfirm = binding.inputPasswordConfirm.getText().toString();

        if (correo == null || codigo.length() != 6) {
            mostrarError("Ingresa el código de 6 dígitos.");
            return;
        }
        if (TextUtils.isEmpty(password) || password.length() < 8) {
            mostrarError("La contraseña debe tener al menos 8 caracteres.");
            return;
        }
        if (!password.equals(passwordConfirm)) {
            mostrarError("Las contraseñas no coinciden.");
            return;
        }

        setCargando(true);
        ApiClient.getApiService(requireContext())
                .resetPassword(new ResetPasswordRequest(correo, codigo, password))
                .enqueue(new Callback<MensajeResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<MensajeResponse> call, @NonNull Response<MensajeResponse> response) {
                        if (!isAdded()) return;
                        setCargando(false);
                        if (response.isSuccessful()) {
                            NotificationBanner.showSuccess(requireActivity(), "Contraseña actualizada. Inicia sesión.");
                            NavHostFragment.findNavController(ResetPasswordFragment.this)
                                    .navigate(R.id.action_resetPassword_to_login);
                        } else {
                            mostrarError(ApiErrorParser.parse(response.errorBody()));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<MensajeResponse> call, @NonNull Throwable t) {
                        if (!isAdded()) return;
                        setCargando(false);
                        mostrarError(ApiErrorParser.networkError());
                    }
                });
    }

    private void setCargando(boolean cargando) {
        binding.btnCambiarPassword.setEnabled(!cargando);
        binding.btnCambiarPassword.setText(cargando ? "Guardando…" : "Cambiar contraseña");
    }

    private void mostrarError(String mensaje) {
        NotificationBanner.showError(requireActivity(), mensaje);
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
