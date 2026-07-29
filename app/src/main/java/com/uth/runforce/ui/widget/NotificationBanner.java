package com.uth.runforce.ui.widget;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.uth.runforce.R;

/**
 * Banner de notificación propio de RunForce (reemplaza Toasts del sistema).
 * Se muestra deslizando desde arriba sobre el contenido de la Activity actual,
 * con icono y color según el tipo de mensaje, y se auto-oculta.
 */
public final class NotificationBanner {

    public enum Type { SUCCESS, ERROR, INFO }

    private static final long VISIBLE_MS = 3400;
    private static final long ANIM_MS = 240;
    private static final int BANNER_TAG_ID = R.id.notificationBannerTag;

    private NotificationBanner() {
    }

    public static void showSuccess(Activity activity, String message) {
        show(activity, message, Type.SUCCESS);
    }

    public static void showError(Activity activity, String message) {
        show(activity, message, Type.ERROR);
    }

    public static void showInfo(Activity activity, String message) {
        show(activity, message, Type.INFO);
    }

    public static void show(Activity activity, String message, Type type) {
        if (activity == null || activity.isFinishing() || message == null || message.trim().isEmpty()) {
            return;
        }
        ViewGroup decorContent = activity.findViewById(android.R.id.content);
        if (decorContent == null) {
            return;
        }

        removeExisting(decorContent);

        View banner = LayoutInflater.from(activity)
                .inflate(R.layout.view_notification_banner, decorContent, false);
        banner.setTag(BANNER_TAG_ID, Boolean.TRUE);

        TextView textMensaje = banner.findViewById(R.id.textMensaje);
        ImageView icono = banner.findViewById(R.id.iconoTipo);
        View bubble = banner.findViewById(R.id.iconoBubble);

        textMensaje.setText(message);
        applyType(activity, icono, bubble, type);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.TOP;
        int sideMargin = dp(activity, 16);
        int topMargin = topInset(decorContent) + dp(activity, 12);
        params.setMargins(sideMargin, topMargin, sideMargin, 0);

        decorContent.addView(banner, params);

        banner.setAlpha(0f);
        banner.setTranslationY(-dp(activity, 40));
        banner.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(ANIM_MS)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        Runnable autoDismiss = () -> dismiss(banner, decorContent);
        banner.setOnClickListener(v -> {
            banner.removeCallbacks(autoDismiss);
            dismiss(banner, decorContent);
        });
        banner.postDelayed(autoDismiss, VISIBLE_MS);
    }

    private static void removeExisting(ViewGroup decorContent) {
        for (int i = decorContent.getChildCount() - 1; i >= 0; i--) {
            View child = decorContent.getChildAt(i);
            if (Boolean.TRUE.equals(child.getTag(BANNER_TAG_ID))) {
                child.animate().cancel();
                decorContent.removeView(child);
            }
        }
    }

    private static void dismiss(View banner, ViewGroup parent) {
        if (banner.getParent() != parent) {
            return;
        }
        banner.animate()
                .alpha(0f)
                .translationY(-dp(banner.getContext(), 40))
                .setDuration(ANIM_MS)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> parent.removeView(banner))
                .start();
    }

    private static void applyType(Context context, ImageView icono, View bubble, Type type) {
        int iconRes;
        int bubbleRes;
        int colorRes;
        switch (type) {
            case ERROR:
                iconRes = R.drawable.ic_notif_error;
                bubbleRes = R.drawable.bg_icon_circle_danger_dim;
                colorRes = R.color.rf_danger;
                break;
            case INFO:
                iconRes = R.drawable.ic_notif_info;
                bubbleRes = R.drawable.bg_icon_circle_blue_dim;
                colorRes = R.color.rf_blue;
                break;
            case SUCCESS:
            default:
                iconRes = R.drawable.ic_notif_success;
                bubbleRes = R.drawable.bg_icon_circle_accent_dim;
                colorRes = R.color.rf_accent;
                break;
        }
        bubble.setBackgroundResource(bubbleRes);
        icono.setImageResource(iconRes);
        icono.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(context, colorRes)));
    }

    private static int topInset(View view) {
        WindowInsetsCompat insets = ViewCompat.getRootWindowInsets(view);
        if (insets == null) {
            return dp(view.getContext(), 24);
        }
        return insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
