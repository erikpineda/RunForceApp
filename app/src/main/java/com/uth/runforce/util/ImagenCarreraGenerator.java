package com.uth.runforce.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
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
                                int ritmoSegKm, int calorias, List<PuntoRuta> puntos,
                                Bitmap mapaCapturado) throws IOException {
        Bitmap bitmap = Bitmap.createBitmap(ANCHO, ALTO, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        // El mapa (la captura real del fragmento, o si no hay, un boceto de
        // la ruta) cubre toda la tarjeta como fondo; los datos van encima,
        // sin paneles opacos detrás, sobre un degradado para que se lean.
        dibujarFondoMapa(canvas, puntos, mapaCapturado);
        dibujarScrims(canvas);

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
        // Nombre único por captura: evita que la app receptora (o su
        // caché de miniaturas) reutilice una vista previa de una imagen
        // anterior compartida con el mismo nombre de archivo.
        File archivo = new File(carpeta, "carrera_compartida_" + System.currentTimeMillis() + ".png");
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

    private static void dibujarFondoMapa(Canvas canvas, List<PuntoRuta> puntos, Bitmap mapaCapturado) {
        canvas.drawColor(Color.parseColor("#0E1013"));

        if (mapaCapturado != null) {
            // "contain": se muestra el mapa completo tal como quedó en pantalla
            // (con la ruta ya encuadrada por la cámara), sin recortarlo, aunque
            // queden franjas del fondo oscuro a los lados.
            float escala = Math.min((float) ANCHO / mapaCapturado.getWidth(), (float) ALTO / mapaCapturado.getHeight());
            float anchoEscalado = mapaCapturado.getWidth() * escala;
            float altoEscalado = mapaCapturado.getHeight() * escala;
            float dx = (ANCHO - anchoEscalado) / 2f;
            float dy = (ALTO - altoEscalado) / 2f;
            canvas.drawBitmap(mapaCapturado, null, new RectF(dx, dy, dx + anchoEscalado, dy + altoEscalado), null);
            return;
        }

        dibujarBocetoRuta(canvas, puntos, Color.parseColor("#C6FF3D"));
    }

    /**
     * Degradados oscuros arriba y abajo (no paneles opacos) para que el
     * título y las métricas se lean encima del mapa sin taparlo.
     */
    private static void dibujarScrims(Canvas canvas) {
        Paint scrimSuperior = new Paint();
        scrimSuperior.setShader(new LinearGradient(0, 0, 0, 260,
                Color.argb(190, 8, 10, 12), Color.argb(0, 8, 10, 12), Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, ANCHO, 260, scrimSuperior);

        float inicioInferior = ALTO - 620;
        Paint scrimInferior = new Paint();
        scrimInferior.setShader(new LinearGradient(0, inicioInferior, 0, ALTO,
                Color.argb(0, 8, 10, 12), Color.argb(225, 8, 10, 12), Shader.TileMode.CLAMP));
        canvas.drawRect(0, inicioInferior, ANCHO, ALTO, scrimInferior);
    }

    private static void dibujarBocetoRuta(Canvas canvas, List<PuntoRuta> puntos, int color) {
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

        float padding = 140f;
        float anchoDisp = ANCHO - padding * 2;
        float altoDisp = ALTO - padding * 2;

        Path path = new Path();
        for (int i = 0; i < puntos.size(); i++) {
            PuntoRuta p = puntos.get(i);
            float x = padding + (float) ((p.getLng() - minLng) / rangoLng) * anchoDisp;
            float yNorm = (float) ((p.getLat() - minLat) / rangoLat);
            float y = ALTO - padding - yNorm * altoDisp;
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
