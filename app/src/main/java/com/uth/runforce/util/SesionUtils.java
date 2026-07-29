package com.uth.runforce.util;

import androidx.fragment.app.Fragment;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.uth.runforce.R;
import com.uth.runforce.data.TokenManager;

public final class SesionUtils {

    private SesionUtils() {
    }

    public static void cerrarSesion(Fragment fragment) {
        TokenManager.getInstance(fragment.requireContext()).clearTokens();
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.nav_graph, true)
                .build();
        NavHostFragment.findNavController(fragment).navigate(R.id.loginFragment, null, options);
    }
}
