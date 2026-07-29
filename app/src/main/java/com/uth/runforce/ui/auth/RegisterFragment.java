package com.uth.runforce.ui.auth;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.uth.runforce.R;
import com.uth.runforce.data.PaisesCache;
import com.uth.runforce.databinding.FragmentRegisterBinding;
import com.uth.runforce.model.MensajeResponse;
import com.uth.runforce.model.Pais;
import com.uth.runforce.model.request.RegistroRequest;
import com.uth.runforce.network.ApiClient;
import com.uth.runforce.network.ApiErrorParser;
import com.uth.runforce.ui.widget.NotificationBanner;
import com.uth.runforce.util.PasswordToggleHelper;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterFragment extends Fragment {

    private FragmentRegisterBinding binding;
    private Pais paisSeleccionado;

    public RegisterFragment() {
        super(R.layout.fragment_register);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentRegisterBinding.bind(view);

        PasswordToggleHelper.attach(binding.inputPassword, binding.btnTogglePassword);
        PasswordToggleHelper.attach(binding.inputPasswordConfirm, binding.btnTogglePasswordConfirm);

        binding.btnBack.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        binding.fieldPais.setOnClickListener(v -> abrirSelectorPais());
        binding.btnCrearCuenta.setOnClickListener(v -> intentarRegistro());
    }

    private void abrirSelectorPais() {
        List<Pais> paises = PaisesCache.get();
        if (paises == null || paises.isEmpty()) {
            cargarPaises();
            return;
        }
        String[] nombres = new String[paises.size()];
        for (int i = 0; i < paises.size(); i++) {
            Pais pais = paises.get(i);
            nombres[i] = pais.getBandera() + "  " + pais.getNombre();
        }
        new AlertDialog.Builder(requireContext())
                .setTitle("Selecciona tu país")
                .setItems(nombres, (dialog, which) -> {
                    paisSeleccionado = paises.get(which);
                    binding.textPaisSeleccionado.setText(
                            paisSeleccionado.getBandera() + "  " + paisSeleccionado.getNombre());
                    binding.textPaisSeleccionado.setTextColor(
                            ContextCompat.getColor(requireContext(), R.color.rf_text));
                })
                .show();
    }

    private void cargarPaises() {
        ApiClient.getApiService(requireContext()).paises().enqueue(new Callback<List<Pais>>() {
            @Override
            public void onResponse(@NonNull Call<List<Pais>> call, @NonNull Response<List<Pais>> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    PaisesCache.set(response.body());
                    abrirSelectorPais();
                } else {
                    mostrarError(ApiErrorParser.parse(response.errorBody()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Pais>> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                mostrarError(ApiErrorParser.networkError());
            }
        });
    }

    private void intentarRegistro() {
        String nombre = binding.inputNombre.getText().toString().trim();
        String correo = binding.inputCorreo.getText().toString().trim();
        String password = binding.inputPassword.getText().toString();
        String passwordConfirm = binding.inputPasswordConfirm.getText().toString();

        if (TextUtils.isEmpty(nombre) || TextUtils.isEmpty(correo) || TextUtils.isEmpty(password)) {
            mostrarError("Completa todos los campos.");
            return;
        }
        if (paisSeleccionado == null) {
            mostrarError("Selecciona tu país.");
            return;
        }
        if (!password.equals(passwordConfirm)) {
            mostrarError("Las contraseñas no coinciden.");
            return;
        }
        if (!binding.checkTerminos.isChecked()) {
            mostrarError("Debes aceptar los términos y la política de privacidad.");
            return;
        }

        setCargando(true);
        RegistroRequest request = new RegistroRequest(nombre, correo, password, paisSeleccionado.getCodigo());
        ApiClient.getApiService(requireContext()).registro(request).enqueue(new Callback<MensajeResponse>() {
            @Override
            public void onResponse(@NonNull Call<MensajeResponse> call, @NonNull Response<MensajeResponse> response) {
                if (!isAdded()) return;
                setCargando(false);
                if (response.isSuccessful()) {
                    Bundle args = new Bundle();
                    args.putString("correo", correo);
                    NavHostFragment.findNavController(RegisterFragment.this)
                            .navigate(R.id.action_register_to_otpVerify, args);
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
        binding.btnCrearCuenta.setEnabled(!cargando);
        binding.btnCrearCuenta.setText(cargando ? "Creando cuenta…" : "Crear cuenta");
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
