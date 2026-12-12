package com.example.ecoenergia.util;

import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.content.res.AppCompatResources;

import com.example.ecoenergia.R;
import com.example.ecoenergia.model.PointsManager;

public final class MedalhasUi {
    // Os desenhos seguem a ordem dos níveis no PointsManager.
    private static final int[] ICONES = {
            R.drawable.ic_medal_sprout,
            R.drawable.ic_medal_leaf,
            R.drawable.ic_medal_tree,
            R.drawable.ic_medal_crown
    };

    private MedalhasUi() { }

    public static int icone(int nivel) {
        return ICONES[nivel];
    }

    public static void mostrar(TextView campo, String medalha) {
        for (int i = 0; i < PointsManager.MEDALHAS.length; i++) {
            if (PointsManager.MEDALHAS[i].equals(medalha)) {
                Drawable desenho = AppCompatResources.getDrawable(campo.getContext(), icone(i));
                int tamanho = Math.round(20 * campo.getResources().getDisplayMetrics().density);
                desenho.setBounds(0, 0, tamanho, tamanho);
                campo.setCompoundDrawablesRelative(desenho, null, null, null);
                campo.setText(medalha);
                campo.setVisibility(View.VISIBLE);
                return;
            }
        }
        campo.setVisibility(View.GONE);
    }
}
