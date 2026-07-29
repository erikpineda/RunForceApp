package com.uth.runforce.ui.splash;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.uth.runforce.R;
import com.uth.runforce.data.PaisesCache;
import com.uth.runforce.data.TokenManager;
import com.uth.runforce.model.Pais;
import com.uth.runforce.network.ApiClient;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SplashFragment extends Fragment {

    public SplashFragment() {
        super(R.layout.fragment_splash);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        prefetchPaises();

        ProgressBar progressBar = view.findViewById(R.id.splashProgress);
        ObjectAnimator animator = ObjectAnimator.ofInt(progressBar, "progress", 0, 100);
        animator.setDuration(1100);
        animator.addListener(new Animator.AnimatorListener() {
            @Override
            public void onAnimationStart(@NonNull Animator animation) {
            }

            @Override
            public void onAnimationEnd(@NonNull Animator animation) {
                navigateNext();
            }

            @Override
            public void onAnimationCancel(@NonNull Animator animation) {
            }

            @Override
            public void onAnimationRepeat(@NonNull Animator animation) {
            }
        });
        animator.start();
    }

    private void navigateNext() {
        if (getView() == null || !isAdded()) {
            return;
        }
        boolean haySesion = TokenManager.getInstance(requireContext()).hasSession();
        int destino = haySesion ? R.id.action_splash_to_home : R.id.action_splash_to_login;
        NavHostFragment.findNavController(this).navigate(destino);
    }

    private void prefetchPaises() {
        if (!PaisesCache.isEmpty()) {
            return;
        }
        ApiClient.getApiService(requireContext()).paises().enqueue(new Callback<List<Pais>>() {
            @Override
            public void onResponse(@NonNull Call<List<Pais>> call, @NonNull Response<List<Pais>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    PaisesCache.set(response.body());
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Pais>> call, @NonNull Throwable t) {
                // Silencioso: la pantalla de Registro reintentará si el caché sigue vacío.
            }
        });
    }
}
