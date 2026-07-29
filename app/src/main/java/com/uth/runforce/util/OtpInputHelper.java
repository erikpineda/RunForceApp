package com.uth.runforce.util;

import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.widget.EditText;

/**
 * Encadena N EditText de un solo dígito para que se comporten como un único
 * campo de código OTP: avanza el foco al escribir y retrocede con borrar.
 */
public final class OtpInputHelper {

    public interface OnCodigoListener {
        void onCambio(String codigo, boolean completo);
    }

    private OtpInputHelper() {
    }

    public static void attach(EditText[] cajas, OnCodigoListener listener) {
        for (int i = 0; i < cajas.length; i++) {
            final int index = i;
            EditText actual = cajas[i];
            actual.setFilters(new InputFilter[]{new InputFilter.LengthFilter(1)});

            actual.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    if (s.length() == 1 && index < cajas.length - 1) {
                        cajas[index + 1].requestFocus();
                    }
                    notificar(cajas, listener);
                }
            });

            actual.setOnKeyListener((v, keyCode, event) -> {
                if (keyCode == KeyEvent.KEYCODE_DEL
                        && event.getAction() == KeyEvent.ACTION_DOWN
                        && actual.getText().length() == 0
                        && index > 0) {
                    EditText anterior = cajas[index - 1];
                    anterior.requestFocus();
                    anterior.setText("");
                }
                return false;
            });
        }
    }

    private static void notificar(EditText[] cajas, OnCodigoListener listener) {
        if (listener == null) return;
        String codigo = obtenerCodigo(cajas);
        listener.onCambio(codigo, codigo.length() == cajas.length);
    }

    public static String obtenerCodigo(EditText[] cajas) {
        StringBuilder sb = new StringBuilder();
        for (EditText caja : cajas) {
            sb.append(caja.getText().toString());
        }
        return sb.toString();
    }

    public static void limpiar(EditText[] cajas) {
        for (EditText caja : cajas) {
            caja.setText("");
        }
        if (cajas.length > 0) {
            cajas[0].requestFocus();
        }
    }
}
