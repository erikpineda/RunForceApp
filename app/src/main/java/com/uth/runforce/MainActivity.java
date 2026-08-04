package com.uth.runforce;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.uth.runforce.data.TokenManager;
import com.uth.runforce.data.local.SyncManager;
import com.uth.runforce.network.ApiClient;
import com.uth.runforce.ui.widget.NotificationBanner;
import com.uth.runforce.util.OneSignalUtils;

public class MainActivity extends AppCompatActivity {

    private NavController navController;

    private View bottomNavBar;
    private LinearLayout navInicio;
    private LinearLayout navProgreso;
    private LinearLayout navRanking;
    private LinearLayout navPerfil;

    private ConnectivityManager.NetworkCallback networkCallback;

    private final ActivityResultLauncher<String> permisoNotificacionesLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> OneSignalUtils.registrarDispositivo(this));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        ApiClient.setAuthEventListener(this::onSessionExpired);

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHostFragment);
        navController = navHostFragment.getNavController();

        setupBottomNav();
        registrarListenerConectividad();

        navController.addOnDestinationChangedListener((controller, destination, arguments) ->
                onDestinationChanged(destination));

        OneSignalUtils.inicializarObservadorSincronizacion(this);

        if (TokenManager.getInstance(this).hasSession()) {
            OneSignalUtils.solicitarPermisoYRegistrar(this, permisoNotificacionesLauncher);
        }
    }

    /**
     * Sincroniza automáticamente las carreras guardadas solo localmente en
     * cuanto el dispositivo recupera conexión a internet.
     */
    private void registrarListenerConectividad() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return;

        NetworkRequest request = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();

        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                SyncManager.sincronizarPendientes(MainActivity.this, cantidad ->
                        runOnUiThread(() -> NotificationBanner.showSuccess(MainActivity.this,
                                cantidad == 1
                                        ? "Se sincronizó 1 carrera pendiente."
                                        : "Se sincronizaron " + cantidad + " carreras pendientes.")));
            }
        };
        cm.registerNetworkCallback(request, networkCallback);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (networkCallback != null) {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                cm.unregisterNetworkCallback(networkCallback);
            }
        }
    }

    private void setupBottomNav() {
        bottomNavBar = findViewById(R.id.bottomNavBar);
        navInicio = findViewById(R.id.navInicio);
        navProgreso = findViewById(R.id.navProgreso);
        navRanking = findViewById(R.id.navRanking);
        navPerfil = findViewById(R.id.navPerfil);
        ImageButton fabNuevaCarrera = findViewById(R.id.fabNuevaCarrera);

        navInicio.setOnClickListener(v -> navigateToTab(R.id.homeFragment));
        navProgreso.setOnClickListener(v -> navigateToTab(R.id.progresoFragment));
        navRanking.setOnClickListener(v -> navigateToTab(R.id.rankingFragment));
        navPerfil.setOnClickListener(v -> navigateToTab(R.id.perfilFragment));
        fabNuevaCarrera.setOnClickListener(v -> iniciarNuevaCarrera());
    }

    private void iniciarNuevaCarrera() {
        if (navController.getCurrentDestination() != null
                && navController.getCurrentDestination().getId() == R.id.countdownFragment) {
            return;
        }
        navController.navigate(R.id.countdownFragment);
    }

    private void navigateToTab(int destinationId) {
        if (navController.getCurrentDestination() != null
                && navController.getCurrentDestination().getId() == destinationId) {
            return;
        }
        NavOptions options = new NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setRestoreState(true)
                .setPopUpTo(R.id.homeFragment, false, true)
                .build();
        navController.navigate(destinationId, null, options);
    }

    private void onDestinationChanged(NavDestination destination) {
        int id = destination.getId();
        boolean esPantallaPrincipal = id == R.id.homeFragment
                || id == R.id.progresoFragment
                || id == R.id.rankingFragment
                || id == R.id.perfilFragment;

        bottomNavBar.setVisibility(esPantallaPrincipal ? View.VISIBLE : View.GONE);

        if (esPantallaPrincipal) {
            setTabActive(navInicio, id == R.id.homeFragment);
            setTabActive(navProgreso, id == R.id.progresoFragment);
            setTabActive(navRanking, id == R.id.rankingFragment);
            setTabActive(navPerfil, id == R.id.perfilFragment);
        }
    }

    private void setTabActive(LinearLayout tab, boolean active) {
        int color = ContextCompat.getColor(this, active ? R.color.rf_accent : R.color.rf_dim);
        ImageView icon = (ImageView) tab.getChildAt(0);
        TextView label = (TextView) tab.getChildAt(1);
        icon.setImageTintList(android.content.res.ColorStateList.valueOf(color));
        label.setTextColor(color);
    }

    private void onSessionExpired() {
        runOnUiThread(() -> {
            // Con varios requests en paralelo, el refresh puede fallar más de una vez
            // casi al mismo tiempo (ver el javadoc de TokenAuthenticator) — evita
            // navegar/mostrar el banner repetido si ya estamos en el login.
            if (navController.getCurrentDestination() != null
                    && navController.getCurrentDestination().getId() == R.id.loginFragment) {
                return;
            }
            NotificationBanner.showError(this, "Tu sesión expiró. Inicia sesión de nuevo.");
            NavOptions options = new NavOptions.Builder()
                    .setPopUpTo(R.id.nav_graph, true)
                    .build();
            navController.navigate(R.id.loginFragment, null, options);
        });
    }
}
