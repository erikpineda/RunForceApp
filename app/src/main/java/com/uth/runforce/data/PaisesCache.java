package com.uth.runforce.data;

import com.uth.runforce.model.Pais;

import java.util.List;

/**
 * Caché en memoria del catálogo de países (GET /paises no pagina y casi no cambia,
 * no hace falta pedirlo en cada pantalla que lo usa).
 */
public final class PaisesCache {

    private static volatile List<Pais> cache;

    private PaisesCache() {
    }

    public static List<Pais> get() {
        return cache;
    }

    public static void set(List<Pais> paises) {
        cache = paises;
    }

    public static boolean isEmpty() {
        return cache == null || cache.isEmpty();
    }

    public static Pais buscarPorCodigo(String codigo) {
        if (cache == null || codigo == null) {
            return null;
        }
        for (Pais pais : cache) {
            if (codigo.equalsIgnoreCase(pais.getCodigo())) {
                return pais;
            }
        }
        return null;
    }
}
