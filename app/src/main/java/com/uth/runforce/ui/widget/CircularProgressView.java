package com.uth.runforce.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.content.ContextCompat;

import com.uth.runforce.R;

/**
 * Anillo de progreso circular (meta semanal en Home), replica el SVG del mockup:
 * pista gris + arco de progreso verde volt empezando en las 12 en punto.
 */
public class CircularProgressView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcBounds = new RectF();

    private float progress = 0f; // 0..1
    private float strokeWidthPx;

    public CircularProgressView(Context context) {
        this(context, null);
    }

    public CircularProgressView(Context context, AttributeSet attrs) {
        super(context, attrs);
        strokeWidthPx = dp(6);

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(strokeWidthPx);
        trackPaint.setColor(ContextCompat.getColor(context, R.color.rf_surface2));

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(strokeWidthPx);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setColor(ContextCompat.getColor(context, R.color.rf_accent));
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    public void setProgress(float fraction) {
        this.progress = Math.max(0f, Math.min(1f, fraction));
        invalidate();
    }

    public void setStrokeWidthDp(float dpValue) {
        strokeWidthPx = dp(dpValue);
        trackPaint.setStrokeWidth(strokeWidthPx);
        progressPaint.setStrokeWidth(strokeWidthPx);
        if (getWidth() > 0 && getHeight() > 0) {
            recalcularBounds(getWidth(), getHeight());
        }
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        recalcularBounds(w, h);
    }

    private void recalcularBounds(int w, int h) {
        float inset = strokeWidthPx / 2f;
        arcBounds.set(inset, inset, w - inset, h - inset);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawOval(arcBounds, trackPaint);
        canvas.drawArc(arcBounds, -90f, 360f * progress, false, progressPaint);
    }
}
