package com.uth.runforce.util;

import android.text.InputType;
import android.widget.EditText;
import android.widget.ImageView;

import com.uth.runforce.R;

public final class PasswordToggleHelper {

    private PasswordToggleHelper() {
    }

    public static void attach(EditText input, ImageView toggle) {
        toggle.setOnClickListener(v -> {
            boolean estaVisible = input.getInputType() ==
                    (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            if (estaVisible) {
                input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                toggle.setImageResource(R.drawable.ic_eye);
            } else {
                input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                toggle.setImageResource(R.drawable.ic_eye_off);
            }
            input.setSelection(input.getText().length());
        });
    }
}
