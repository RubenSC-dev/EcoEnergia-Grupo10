package com.example.ecoenergia.model;

import com.example.ecoenergia.R;

public class ConsumptionCategory {
    public static final String ILUMINACAO = "Iluminação";
    public static final String CLIMATIZACAO = "Climatização";
    public static final String COZINHA = "Cozinha";
    public static final String ELETRODOMESTICOS = "Eletrodomésticos";
    public static final String INFORMATICA = "Informática";
    public static final String OUTROS = "Outros";

    public static final String[] TODAS = {
            ILUMINACAO,
            CLIMATIZACAO,
            COZINHA,
            ELETRODOMESTICOS,
            INFORMATICA,
            OUTROS
    };

    public static int getIconResId(String categoria) {
        if (categoria == null) return R.drawable.ic_more;
        switch (categoria) {
            case ILUMINACAO:
                return R.drawable.ic_lightbulb;
            case CLIMATIZACAO:
                return R.drawable.ic_ac;
            case COZINHA:
            case ELETRODOMESTICOS:
                return R.drawable.ic_bolt;
            default:
                return R.drawable.ic_more;
        }
    }
}
