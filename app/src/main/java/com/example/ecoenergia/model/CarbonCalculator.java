package com.example.ecoenergia.model;

public final class CarbonCalculator {
    // Valores ilustrativos, não são medições reais nem fatores oficiais verificados.
    public static final double DEFAULT_EMISSION_FACTOR = 0.174; // kg CO2/kWh
    public static final double CAR_EMISSION_PER_KM = 0.192; // kg CO2/km

    private CarbonCalculator() { }

    // Emissões estimadas = consumo (kWh) x fator de emissão (kg CO2/kWh).
    public static double calcularEmissoes(double kwh, double fatorEmissao) {
        return kwh * fatorEmissao;
    }

    // Distância equivalente = emissões / emissões estimadas por km de carro.
    public static int calcularKmCarro(double emissoes) {
        return (int) Math.min(Integer.MAX_VALUE, Math.round(emissoes / CAR_EMISSION_PER_KM));
    }

    public static float[] calcularHistorico(float[] consumos, double fatorEmissao) {
        float[] emissoes = new float[consumos.length];
        for (int i = 0; i < consumos.length; i++) {
            emissoes[i] = (float) calcularEmissoes(consumos[i], fatorEmissao);
        }
        return emissoes;
    }
}
