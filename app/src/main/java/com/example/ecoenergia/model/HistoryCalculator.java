package com.example.ecoenergia.model;

import java.time.LocalDate;
import java.time.DayOfWeek;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

// Agrupa os registos já filtrados, sem inventar horas de utilização.
public final class HistoryCalculator {
    private HistoryCalculator() { }
    public static String[] labels(int periodo, LocalDate hoje) {
        switch (periodo) {
            case 0: return new String[]{"Hoje"};
            case 1: return new String[]{"Seg","Ter","Qua","Qui","Sex","Sáb","Dom"};
            case 2: return hoje.lengthOfMonth() > 28 ? new String[]{"1–7","8–14","15–21","22–28","29–"+hoje.lengthOfMonth()} : new String[]{"1–7","8–14","15–21","22–28"};
            case 3: return new String[]{"Jan","Fev","Mar","Abr","Mai","Jun","Jul","Ago","Set","Out","Nov","Dez"};
            default:
                String[] anos = new String[5];
                anos[0] = "Ant.";
                for (int i = 1; i < anos.length; i++) anos[i] = String.valueOf(hoje.getYear()-4+i);
                return anos;
        }
    }
    public static float[] agrupar(List<Consumption> lista, int periodo, LocalDate hoje) {
        float[] valores = new float[labels(periodo,hoje).length];
        LocalDate segunda = hoje.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        for (Consumption c : lista) {
            LocalDate data = EnergyCalculator.parseDate(c.getDataIso());
            if (data == null || data.isAfter(hoje)) continue;
            int indice;
            switch (periodo) {
                case 0: if (!data.equals(hoje)) continue; indice=0; break;
                case 1: if(data.isBefore(segunda))continue; indice=data.getDayOfWeek().getValue()-1; break;
                case 2: if(data.getYear()!=hoje.getYear()||data.getMonth()!=hoje.getMonth())continue; indice=(data.getDayOfMonth()-1)/7; break;
                case 3: if(data.getYear()!=hoje.getYear())continue; indice=data.getMonthValue()-1; break;
                default: indice=Math.max(0,data.getYear()-hoje.getYear()+4);
            }
            valores[indice]+=(float)c.getKwh();
        }
        return valores;
    }
}
