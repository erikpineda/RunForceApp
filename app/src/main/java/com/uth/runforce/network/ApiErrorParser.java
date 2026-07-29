package com.uth.runforce.network;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.Map;

import okhttp3.ResponseBody;

/**
 * Interpreta las respuestas de error del backend. Formato principal documentado:
 * {"error": true, "detalle": "mensaje"} o {"error": true, "detalle": {"campo": ["mensaje"]}}
 * También tolera formatos que DRF puede devolver sin pasar por ese envoltorio
 * (p.ej. errores de validación de serializer: {"campo": ["mensaje"]}, o el
 * {"detail": "mensaje"} por defecto de DRF), para no perder el mensaje real del API.
 */
public final class ApiErrorParser {

    private static final String MENSAJE_GENERICO = "Ocurrió un error inesperado.";

    private ApiErrorParser() {
    }

    public static String parse(ResponseBody errorBody) {
        if (errorBody == null) {
            return MENSAJE_GENERICO;
        }
        try {
            String body = errorBody.string();
            if (body == null || body.trim().isEmpty()) {
                return MENSAJE_GENERICO;
            }
            JsonElement raiz = JsonParser.parseString(body);
            if (!raiz.isJsonObject()) {
                return MENSAJE_GENERICO;
            }
            JsonObject objeto = raiz.getAsJsonObject();

            if (objeto.has("detalle")) {
                return extractMessage(objeto.get("detalle"));
            }
            if (objeto.has("detail")) {
                return extractMessage(objeto.get("detail"));
            }
            String mensajeCampos = extraerDeObjetoDeCampos(objeto);
            return mensajeCampos != null ? mensajeCampos : MENSAJE_GENERICO;
        } catch (Exception e) {
            return MENSAJE_GENERICO;
        }
    }

    private static String extractMessage(JsonElement detalle) {
        if (detalle == null || detalle.isJsonNull()) {
            return MENSAJE_GENERICO;
        }
        if (detalle.isJsonPrimitive()) {
            return detalle.getAsString();
        }
        if (detalle.isJsonObject()) {
            String mensaje = extraerDeObjetoDeCampos(detalle.getAsJsonObject());
            return mensaje != null ? mensaje : MENSAJE_GENERICO;
        }
        if (detalle.isJsonArray() && detalle.getAsJsonArray().size() > 0) {
            return detalle.getAsJsonArray().get(0).getAsString();
        }
        return MENSAJE_GENERICO;
    }

    /**
     * Formato de validación por defecto de DRF sin envoltorio: {"campo": ["mensaje"], ...}
     * Ignora la clave "error" (solo un booleano de marca, no un campo con mensaje).
     */
    private static String extraerDeObjetoDeCampos(JsonObject objeto) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, JsonElement> entry : objeto.entrySet()) {
            if ("error".equals(entry.getKey())) {
                continue;
            }
            JsonElement value = entry.getValue();
            String mensaje;
            if (value.isJsonArray() && value.getAsJsonArray().size() > 0) {
                mensaje = value.getAsJsonArray().get(0).getAsString();
            } else if (value.isJsonPrimitive()) {
                mensaje = value.getAsString();
            } else {
                continue;
            }
            if (sb.length() > 0) {
                sb.append("\n");
            }
            sb.append(mensaje);
        }
        return sb.length() > 0 ? sb.toString() : null;
    }

    public static String networkError() {
        return "No se pudo conectar. Revisa tu conexión a internet.";
    }
}
