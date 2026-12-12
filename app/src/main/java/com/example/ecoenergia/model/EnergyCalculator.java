package com.example.ecoenergia.model;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class EnergyCalculator {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter
            .ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final Locale PT = Locale.forLanguageTag("pt-PT");
    public static final double DEFAULT_PRICE_KWH = 0.21;

    private EnergyCalculator() { }

    // Converte watts e minutos de utilização em kWh.
    public static double calcularKwh(double potenciaW, double minutos) {
        if (!Double.isFinite(potenciaW) || !Double.isFinite(minutos)
                || potenciaW <= 0 || minutos <= 0) throw new IllegalArgumentException("Valores inválidos");
        double kwh = potenciaW / 1000.0 * (minutos / 60.0);
        if (!Double.isFinite(kwh) || kwh <= 0) throw new IllegalArgumentException("Consumo inválido");
        return kwh;
    }

    // Intervalo inclusivo de datas, usado no histórico.
    public static List<Consumption> filtrarPorDatas(List<Consumption> consumos, LocalDate inicio, LocalDate fim) {
        List<Consumption> resultado = new ArrayList<>();
        for (Consumption consumo : consumos) {
            LocalDate data = parseDate(consumo.getDataIso());
            if (data != null && !data.isBefore(inicio) && !data.isAfter(fim)) resultado.add(consumo);
        }
        return resultado;
    }

    // A data escolhida no formulário determina o mês, não a data de criação do registo.
    public static LocalDate parseDate(String date) {
        if (date == null) return null;
        try {
            return LocalDate.parse(date, DATE_FORMAT);
        } catch (DateTimeParseException e) {
            try {
                return LocalDate.parse(date);
            } catch (DateTimeParseException ignored) {
                return null;
            }
        }
    }

    private static List<Consumption> consumosDoMes(List<Consumption> consumos, YearMonth mes) {
        List<Consumption> resultado = new ArrayList<>();
        for (Consumption consumo : consumos) {
            LocalDate data = parseDate(consumo.getDataIso());
            if (data != null && YearMonth.from(data).equals(mes)) resultado.add(consumo);
        }
        return resultado;
    }

    public static double calcularConsumo(List<Consumption> consumos, YearMonth mes) {
        double total = 0;
        for (Consumption consumo : consumosDoMes(consumos, mes)) total += consumo.getKwh();
        return total;
    }

    // Custo estimado = energia consumida (kWh) x preço por kWh.
    public static double calcularCusto(double kwh, double precoKwh) {
        return kwh * precoKwh;
    }

    public static Map<String, Double> calcularPercentagens(List<Consumption> consumos, YearMonth mes) {
        Map<String, Double> percentagens = new HashMap<>();
        double total = calcularConsumo(consumos, mes);
        if (total <= 0) return percentagens; // Evita dividir por zero.
        for (Consumption consumo : consumosDoMes(consumos, mes)) {
            String categoria = consumo.getCategoria();
            double percentagem = consumo.getKwh() / total * 100;
            percentagens.put(categoria, percentagens.getOrDefault(categoria, 0.0) + percentagem);
        }
        return percentagens;
    }

    // Histórico dos últimos quatro meses, incluindo o mês atual.
    public static float[] calcularHistorico(List<Consumption> consumos, YearMonth mesAtual) {
        float[] valores = new float[4];
        for (int i = 0; i < valores.length; i++) {
            valores[i] = (float) calcularConsumo(consumos, mesAtual.minusMonths(3 - i));
        }
        return valores;
    }

    public static String[] getMesesHistorico(YearMonth mesAtual) {
        String[] meses = new String[4];
        DateTimeFormatter formato = DateTimeFormatter.ofPattern("MMM", PT);
        for (int i = 0; i < meses.length; i++) {
            String nome = mesAtual.minusMonths(3 - i).format(formato).replace(".", "");
            meses[i] = nome.substring(0, 1).toUpperCase(PT) + nome.substring(1);
        }
        return meses;
    }
}
