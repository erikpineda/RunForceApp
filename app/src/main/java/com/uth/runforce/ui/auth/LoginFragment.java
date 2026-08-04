package com.uth.runforce.ui.auth;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.uth.runforce.R;
import com.uth.runforce.data.TokenManager;
import com.uth.runforce.databinding.FragmentLoginBinding;
import com.uth.runforce.model.AuthTokens;
import com.uth.runforce.model.request.GoogleLoginRequest;
import com.uth.runforce.model.request.LoginRequest;
import com.uth.runforce.network.ApiClient;
import com.uth.runforce.network.ApiErrorParser;
import com.uth.runforce.ui.widget.NotificationBanner;
import com.uth.runforce.util.OneSignalUtils;
import com.uth.runforce.util.PasswordToggleHelper;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginFragment extends Fragment {

    private static final String WEB_CLIENT_ID_PLACEHOLDER = "REEMPLAZAR_CON_WEB_CLIENT_ID";
    private static final String KEY_CORREO = "correo_tecleado";
    private static final String KEY_PASSWORD = "password_tecleado";

    private FragmentLoginBinding binding;
    private GoogleSignInClient googleSignInClient;

    private final ActivityResultLauncher<Intent> googleSignInLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), this::onGoogleSignInResult);

    private final ActivityResultLauncher<String> permisoNotificacionesLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            granted -> OneSignalUtils.registrarDispositivo(requireContext()));

    public LoginFragment() {
        super(R.layout.fragment_login);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentLoginBinding.bind(view);

        if (savedInstanceState != null) {
            binding.inputCorreo.setText(savedInstanceState.getString(KEY_CORREO, ""));
            binding.inputPassword.setText(savedInstanceState.getString(KEY_PASSWORD, ""));
        }

        PasswordToggleHelper.attach(binding.inputPassword, binding.btnTogglePassword);

        binding.btnLogin.setOnClickListener(v -> intentarLogin());
        binding.linkOlvidePassword.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_login_to_forgotPassword));
        binding.linkRegistro.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_login_to_register));
        binding.btnGoogle.setOnClickListener(v -> intentarLoginGoogle());
    }

    private void intentarLoginGoogle() {
        String webClientId = getString(R.string.google_web_client_id);
        if (WEB_CLIENT_ID_PLACEHOLDER.equals(webClientId)) {
            NotificationBanner.showInfo(requireActivity(),
                    "Falta configurar el Web Client ID de Google en strings.xml para activar este botón.");
            return;
        }

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(webClientId)
                .requestEmail()
                .build();
        googleSignInClient = GoogleSignIn.getClient(requireContext(), gso);

        // Fuerza el selector de cuenta en cada intento, en vez de reusar la última sesión de Google.
        googleSignInClient.signOut().addOnCompleteListener(task ->
                googleSignInLauncher.launch(googleSignInClient.getSignInIntent()));
    }

    private void onGoogleSignInResult(ActivityResult result) {
        Log.d("LoginFragment", "Google Sign-In result code: " + result.getResultCode());
        if (result.getResultCode() != Activity.RESULT_OK || result.getData() == null) {
            Log.w("LoginFragment", "Google Sign-In cancelado o fallido");
            return;
        }
        Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
        try {
            GoogleSignInAccount cuenta = task.getResult(ApiException.class);
            String idToken = cuenta.getIdToken();
            Log.d("LoginFragment", "Google Sign-In exitoso, token obtenido: " + (idToken != null));
            if (idToken == null) {
                mostrarError("No se pudo obtener el token de Google. Intenta de nuevo.");
                return;
            }
            enviarTokenGoogleAlBackend(idToken);
        } catch (ApiException e) {
            Log.e("LoginFragment", "Error en Google Sign-In: Código " + e.getStatusCode(), e);
            mostrarError("Error Google (" + e.getStatusCode() + "). Revisa tu SHA-1 y configuración.");
        }
    }

    private void enviarTokenGoogleAlBackend(String idToken) {
        setCargando(true);
        ApiClient.getApiService(requireContext()).loginGoogle(new GoogleLoginRequest(idToken))
                .enqueue(new Callback<AuthTokens>() {
                    @Override
                    public void onResponse(@NonNull Call<AuthTokens> call, @NonNull Response<AuthTokens> response) {
                        if (!isAdded()) return;
                        setCargando(false);
                        if (response.isSuccessful() && response.body() != null) {
                            TokenManager.getInstance(requireContext())
                                    .saveTokens(response.body().getAccess(), response.body().getRefresh());
                            OneSignalUtils.solicitarPermisoYRegistrar(requireContext(), permisoNotificacionesLauncher);
                            NavHostFragment.findNavController(LoginFragment.this)
                                    .navigate(R.id.action_login_to_home);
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

    private void intentarLogin() {
        String correo = binding.inputCorreo.getText().toString().trim();
        String password = binding.inputPassword.getText().toString();

        if (TextUtils.isEmpty(correo) || TextUtils.isEmpty(password)) {
            mostrarError("Ingresa tu correo y contraseña.");
            return;
        }

        setCargando(true);
        ApiClient.getApiService(requireContext()).login(new LoginRequest(correo, password))
                .enqueue(new Callback<AuthTokens>() {
                    @Override
                    public void onResponse(@NonNull Call<AuthTokens> call, @NonNull Response<AuthTokens> response) {
                        if (!isAdded()) return;
                        setCargando(false);
                        if (response.isSuccessful() && response.body() != null) {
                            TokenManager.getInstance(requireContext())
                                    .saveTokens(response.body().getAccess(), response.body().getRefresh());
                            OneSignalUtils.solicitarPermisoYRegistrar(requireContext(), permisoNotificacionesLauncher);
                            NavHostFragment.findNavController(LoginFragment.this)
                                    .navigate(R.id.action_login_to_home);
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
        binding.btnLogin.setEnabled(!cargando);
        binding.btnLogin.setText(cargando ? "Ingresando…" : "Iniciar sesión");
    }

    private void mostrarError(String mensaje) {
        NotificationBanner.showError(requireActivity(), mensaje);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (binding != null) {
            outState.putString(KEY_CORREO, binding.inputCorreo.getText().toString());
            outState.putString(KEY_PASSWORD, binding.inputPassword.getText().toString());
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
