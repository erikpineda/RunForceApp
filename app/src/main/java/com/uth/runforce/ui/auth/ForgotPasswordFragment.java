package com.uth.runforce.ui.auth;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.uth.runforce.R;
import com.uth.runforce.databinding.FragmentForgotPasswordBinding;
import com.uth.runforce.model.MensajeResponse;
import com.uth.runforce.model.request.OlvidePasswordRequest;
import com.uth.runforce.network.ApiClient;
import com.uth.runforce.network.ApiErrorParser;
import com.uth.runforce.ui.widget.NotificationBanner;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ForgotPasswordFragment extends Fragment {

    private FragmentForgotPasswordBinding binding;

    public ForgotPasswordFragment() {
        super(R.layout.fragment_forgot_password);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentForgotPasswordBinding.bind(view);

        binding.btnEnviarCodigo.setOnClickListener(v -> enviarCodigo());
    }

    private void enviarCodigo() {
        String correo = binding.inputCorreo.getText().toString().trim();

        if (TextUtils.isEmpty(correo) || !Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            mostrarError("Ingresa un correo válido.");
            return;
        }

        setCargando(true);
        ApiClient.getApiService(requireContext()).olvidePassword(new OlvidePasswordRequest(correo))
                .enqueue(new Callback<MensajeResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<MensajeResponse> call, @NonNull Response<MensajeResponse> response) {
                        if (!isAdded()) return;
                        setCargando(false);
                        if (response.isSuccessful()) {
                            if (response.body() != null && response.body().getMensaje() != null) {
                                NotificationBanner.showSuccess(requireActivity(), response.body().getMensaje());
                            }
                            Bundle args = new Bundle();
                            args.putString("correo", correo);
                            NavHostFragment.findNavController(ForgotPasswordFragment.this)
                                    .navigate(R.id.action_forgotPassword_to_resetPassword, args);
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
        binding.btnEnviarCodigo.setEnabled(!cargando);
        binding.btnEnviarCodigo.setText(cargando ? "Enviando…" : "Enviar código OTP");
    }

    private void mostrarError(String mensaje) {
        NotificationBanner.showError(requireActivity(), mensaje);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
