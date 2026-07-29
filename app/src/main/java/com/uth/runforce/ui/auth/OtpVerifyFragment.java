package com.uth.runforce.ui.auth;

import android.content.Context;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.SpannableStringBuilder;
import android.text.style.StyleSpan;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.uth.runforce.R;
import com.uth.runforce.data.TokenManager;
import com.uth.runforce.databinding.FragmentOtpVerifyBinding;
import com.uth.runforce.model.AuthTokens;
import com.uth.runforce.model.request.VerificarOtpRequest;
import com.uth.runforce.network.ApiClient;
import com.uth.runforce.network.ApiErrorParser;
import com.uth.runforce.ui.widget.NotificationBanner;
import com.uth.runforce.util.CorreoUtils;
import com.uth.runforce.util.OneSignalUtils;
import com.uth.runforce.util.OtpInputHelper;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class OtpVerifyFragment extends Fragment {

    private static final long DURACION_ESPERA_MS = 60_000;

    private FragmentOtpVerifyBinding binding;
    private String correo;
    private EditText[] boxes;
    private CountDownTimer countDownTimer;

    private final ActivityResultLauncher<String> permisoNotificacionesLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            granted -> OneSignalUtils.registrarDispositivo(requireContext()));

    public OtpVerifyFragment() {
        super(R.layout.fragment_otp_verify);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentOtpVerifyBinding.bind(view);

        correo = getArguments() != null ? getArguments().getString("correo") : null;
        boxes = new EditText[]{binding.otpBox0, binding.otpBox1, binding.otpBox2,
                binding.otpBox3, binding.otpBox4, binding.otpBox5};

        mostrarCorreoEnmascarado();
        iniciarCuentaRegresiva();

        OtpInputHelper.attach(boxes, (codigo, completo) -> binding.btnVerificar.setEnabled(completo));

        binding.btnVerificar.setOnClickListener(v -> verificarCodigo());

        boxes[0].post(() -> {
            boxes[0].requestFocus();
            InputMethodManager imm = (InputMethodManager) requireContext()
                    .getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(boxes[0], InputMethodManager.SHOW_IMPLICIT);
            }
        });
    }

    private void mostrarCorreoEnmascarado() {
        String enmascarado = CorreoUtils.enmascarar(correo);
        SpannableStringBuilder builder = new SpannableStringBuilder("Enviamos un código a\n" + enmascarado);
        int inicioNegrita = "Enviamos un código a\n".length();
        builder.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), inicioNegrita, builder.length(), 0);
        binding.textCorreoEnmascarado.setText(builder);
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
        OtpInputHelper.limpiar(boxes);
        binding.btnVerificar.setEnabled(false);
        NotificationBanner.showInfo(requireActivity(),
                "Revisa tu correo, el código anterior sigue siendo válido por unos minutos más.");
        iniciarCuentaRegresiva();
    }

    private void verificarCodigo() {
        String codigo = OtpInputHelper.obtenerCodigo(boxes);
        if (codigo.length() != 6 || correo == null) {
            return;
        }

        setCargando(true);
        ApiClient.getApiService(requireContext()).verificarOtp(new VerificarOtpRequest(correo, codigo))
                .enqueue(new Callback<AuthTokens>() {
                    @Override
                    public void onResponse(@NonNull Call<AuthTokens> call, @NonNull Response<AuthTokens> response) {
                        if (!isAdded()) return;
                        setCargando(false);
                        if (response.isSuccessful() && response.body() != null) {
                            TokenManager.getInstance(requireContext())
                                    .saveTokens(response.body().getAccess(), response.body().getRefresh());
                            OneSignalUtils.solicitarPermisoYRegistrar(requireContext(), permisoNotificacionesLauncher);
                            NavHostFragment.findNavController(OtpVerifyFragment.this)
                                    .navigate(R.id.action_otpVerify_to_home);
                        } else {
                            mostrarError(ApiErrorParser.parse(response.errorBody()));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<AuthTokens> call, @NonNull Throwable t) {
                        if (!isAdded()) return;
                        setCargando(false);
                        mostrarError(ApiErrorParser.networkError());
                    }
                });
    }

    private void setCargando(boolean cargando) {
        binding.btnVerificar.setEnabled(!cargando);
        binding.btnVerificar.setText(cargando ? "Verificando…" : "Verificar código");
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
