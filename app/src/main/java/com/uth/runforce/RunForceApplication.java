package com.uth.runforce;

import android.app.Application;
import android.util.Log;

import com.onesignal.OneSignal;

public class RunForceApplication extends Application {

    /** Debe coincidir con el valor sin reemplazar de R.string.onesignal_app_id. */
    public static final String ONESIGNAL_APP_ID_PLACEHOLDER = "REEMPLAZAR_CON_ONESIGNAL_APP_ID";

    /**
     * true solo si initWithContext se llegó a ejecutar. Mientras el App ID siga
     * siendo el placeholder, cualquier OneSignal.* lanza "Must call
     * 'initWithContext' before use" — el resto del código debe revisar este
     * flag antes de tocar el SDK.
     */
    private static boolean oneSignalListo = false;

    public static boolean isOneSignalListo() {
        return oneSignalListo;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        inicializarOneSignal();
    }

    private void inicializarOneSignal() {
        String appId = getString(R.string.onesignal_app_id);
        if (ONESIGNAL_APP_ID_PLACEHOLDER.equals(appId)) {
            Log.w("RunForceApplication", "OneSignal no inicializado: falta reemplazar onesignal_app_id en strings.xml");
            return;
        }
        OneSignal.initWithContext(this, appId);
        oneSignalListo = true;
    }
}
