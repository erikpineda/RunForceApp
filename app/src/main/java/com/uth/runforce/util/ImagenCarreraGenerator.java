package com.uth.runforce.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

import androidx.core.content.res.ResourcesCompat;

import com.uth.runforce.R;
import com.uth.runforce.model.PuntoRuta;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * Genera la imagen de tarjeta de resumen (distancia, tiempo, ritmo, boceto
 * de la ruta) para compartir en el Estado de WhatsApp.
 */
public final class ImagenCarreraGenerator {

    private static final int ANCHO = 1080;
    private static final int ALTO = 1350;

    private ImagenCarreraGenerator() {
    }

    public static File generar(Context context, String titulo, double distanciaKm, long duracionSeg,
                                int ritmoSegKm, int calorias, List<PuntoRuta> puntos) throws IOException {
        Bitmap bitmap = Bitmap.createBitmap(ANCHO, ALTO, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.parseColor("#0E1013"));

        Typeface barlowExtraBold = ResourcesCompat.getFont(context, R.font.barlow_condensed_extrabold);
        Typeface barlowBold = ResourcesCompat.getFont(context, R.font.barlow_condensed_bold);
        Typeface interSemibold = ResourcesCompat.getFont(context, R.font.inter_semibold);
        Typeface interRegular = ResourcesCompat.getFont(context, R.font.inter_regular);

        int accent = Color.parseColor("#C6FF3D");
        int textoDim = Color.parseColor("#8A919B");
        int textoClaro = Color.parseColor("#F2F4F6");

        // Marca
        Paint marca = crearPaint(interSemibold, 30f, accent);
        canvas.drawText("RUNFORCE", 70, 110, marca);

        // Título de la carrera
        Paint tituloPaint = crearPaint(barlowBold, 40f, textoClaro);
        canvas.drawText(recortar(titulo, 28), 70, 175, tituloPaint);

        // Boceto de la ruta
        dibujarBocetoRuta(canvas, puntos, accent, 70, 230, ANCHO - 70, 630);

        // Distancia grande
        Paint kmPaint = crearPaint(barlowExtraBold, 190f, textoClaro);
        String textoKm = String.format(Locale.US, "%.2f", distanciaKm);
        canvas.drawText(textoKm, 70, 900, kmPaint);

        Paint kmLabel = crearPaint(interSemibold, 28f, textoDim);
        canvas.drawText("KILÓMETROS", 74, 945, kmLabel);

        // Fila de métricas secundarias
        float y1 = 1060;
        float y2 = 1100;
        dibujarMetrica(canvas, 70, y1, y2, FormatoUtils.formatearDuracion(duracionSeg), "TIEMPO",
                barlowBold, interSemibold, textoClaro, textoDim);
        dibujarMetrica(canvas, 420, y1, y2, FormatoUtils.formatearRitmo(ritmoSegKm), "RITMO /KM",
                barlowBold, interSemibold, textoClaro, textoDim);
        dibujarMetrica(canvas, 770, y1, y2, String.valueOf(calorias), "KCAL",
                barlowBold, interSemibold, textoClaro, textoDim);

        // Pie de marca
        Paint pie = crearPaint(interRegular, 24f, textoDim);
        canvas.drawText("Corre. Compite. Comparte.", 70, ALTO - 60, pie);

        File carpeta = new File(context.getCacheDir(), "compartidos");
        if (!carpeta.exists()) {
            carpeta.mkdirs();
        }
        File archivo = new File(carpeta, "carrera_compartida.png");
        try (FileOutputStream out = new FileOutputStream(archivo)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        return archivo;
    }

    private static void dibujarMetrica(Canvas canvas, float x, float yValor, float yLabel, String valor,
                                        String etiqueta, Typeface fuenteValor, Typeface fuenteLabel,
                                        int colorValor, int colorLabel) {
        canvas.drawText(valor, x, yValor, crearPaint(fuenteValor, 44f, colorValor));
        canvas.drawText(etiqueta, x, yLabel, crearPaint(fuenteLabel, 20f, colorLabel));
    }

    private static void dibujarBocetoRuta(Canvas canvas, List<PuntoRuta> puntos, int color,
                                           float left, float top, float right, float bottom) {
        Paint fondo = new Paint(Paint.ANTI_ALIAS_FLAG);
        fondo.setColor(Color.parseColor("#12151A"));
        RectF area = new RectF(left, top, right, bottom);
        canvas.drawRoundRect(area, 28f, 28f, fondo);

        if (puntos == null || puntos.size() < 2) {
            return;
        }

        double minLat = Double.MAX_VALUE, maxLat = -Double.MAX_VALUE;
        double minLng = Double.MAX_VALUE, maxLng = -Double.MAX_VALUE;
        for (PuntoRuta p : puntos) {
            minLat = Math.min(minLat, p.getLat());
            maxLat = Math.max(maxLat, p.getLat());
            minLng = Math.min(minLng, p.getLng());
            maxLng = Math.max(maxLng, p.getLng());
        }
        double rangoLat = Math.max(maxLat - minLat, 0.0001);
        double rangoLng = Math.max(maxLng - minLng, 0.0001);

        float padding = 60f;
        float anchoDisp = area.width() - padding * 2;
        float altoDisp = area.height() - padding * 2;

        Path path = new Path();
        for (int i = 0; i < puntos.size(); i++) {
            PuntoRuta p = puntos.get(i);
            float x = area.left + padding + (float) ((p.getLng() - minLng) / rangoLng) * anchoDisp;
            float yNorm = (float) ((p.getLat() - minLat) / rangoLat);
            float y = area.bottom - padding - yNorm * altoDisp;
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }

        Paint rutaPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        rutaPaint.setStyle(Paint.Style.STROKE);
        rutaPaint.setStrokeWidth(8f);
        rutaPaint.setStrokeCap(Paint.Cap.ROUND);
        rutaPaint.setStrokeJoin(Paint.Join.ROUND);
        rutaPaint.setColor(color);
        canvas.drawPath(path, rutaPaint);
    }

    private static Paint crearPaint(Typeface tipografia, float tamano, int color) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(tipografia);
        paint.setTextSize(tamano);
        paint.setColor(color);
        return paint;
    }

    private static String recortar(String texto, int maxCaracteres) {
        if (texto == null || texto.isEmpty()) {
            return "Mi carrera";
        }
        return texto.length() > maxCaracteres ? texto.substring(0, maxCaracteres) + "…" : texto;
    }
}
