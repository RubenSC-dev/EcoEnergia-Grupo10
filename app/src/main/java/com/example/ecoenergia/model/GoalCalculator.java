package com.example.ecoenergia.model;

import java.time.YearMonth;
import java.util.List;

public final class GoalCalculator {
    public static final String[] TIPOS = {"kwh", "reducao", "euros"};
    public static final String[] NOMES = {"Limite de consumo (kWh)", "Redução mensal (%)", "Orçamento mensal (€)"};
    private GoalCalculator() { }

    public static boolean valido(String tipo, double valor) {
        if (!Double.isFinite(valor) || valor <= 0) return false;
        if ("reducao".equals(tipo)) return valor < 100;
        return ("kwh".equals(tipo) || "euros".equals(tipo)) && valor <= 1000000;
    }

    // Na redução, o limite em kWh depende do mês anterior.
    public static double limite(Goal meta, List<Consumption> lista) {
        if ("reducao".equals(meta.getTipo())) {
            double anterior = EnergyCalculator.calcularConsumo(lista, YearMonth.parse(meta.getMes()).minusMonths(1));
            if (anterior <= 0) return Double.NaN;
            return anterior * ((100 - meta.getLimite()) / 100);
        }
        return meta.getLimite();
    }
    public static double utilizado(Goal meta, List<Consumption> lista) {
        double kwh = EnergyCalculator.calcularConsumo(lista, YearMonth.parse(meta.getMes()));
        return "euros".equals(meta.getTipo()) ? kwh * meta.getPreco() : kwh;
    }
    // Só se avalia um mês terminado com registos, nunca um mês vazio ou em curso.
    public static boolean cumprida(Goal meta, List<Consumption> lista, YearMonth agora) {
        if (!valido(meta.getTipo(), meta.getLimite())) return false;
        YearMonth mes = YearMonth.parse(meta.getMes());
        double limite = limite(meta, lista);
        return mes.isBefore(agora) && EnergyCalculator.calcularConsumo(lista, mes) > 0
                && Double.isFinite(limite) && utilizado(meta, lista) <= limite + 4 * Math.ulp(limite);
    }
}
