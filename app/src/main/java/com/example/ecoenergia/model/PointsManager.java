package com.example.ecoenergia.model;

import java.util.HashSet;
import java.util.Set;

public class PointsManager {
    public static final int PONTOS_POR_DICA = 25;
    public static final int PONTOS_POR_META = 50;
    public static final int[] LIMITES = {50, 200, 500, 1000};
    public static final String[] MEDALHAS = {"Eco Iniciante", "Eco Consciente", "Eco Especialista", "Eco Mestre"};
    private int pontosVerdes;
    private final Set<String> concluidos = new HashSet<>();

    public static String medalha(int pontos) {
        String nome = "Sem medalha";
        for (int i = 0; i < LIMITES.length; i++) if (pontos >= LIMITES[i]) nome = MEDALHAS[i];
        return nome;
    }
    public int getMetaPontos() {
        for (int limite : LIMITES) if (pontosVerdes < limite) return limite;
        return LIMITES[LIMITES.length - 1];
    }
    public int getPontosVerdes() { return pontosVerdes; }
    public int getPontosPorDica() { return PONTOS_POR_DICA; }
    public boolean concluido(String id) { return concluidos.contains(id); }
    public void carregar(int pontos, Set<String> ids) {
        pontosVerdes = Math.max(0, pontos); concluidos.clear(); concluidos.addAll(ids);
    }
    public void reset() { pontosVerdes = 0; concluidos.clear(); }
}
