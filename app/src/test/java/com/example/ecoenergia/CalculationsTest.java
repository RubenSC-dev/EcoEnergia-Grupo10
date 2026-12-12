package com.example.ecoenergia;

import com.example.ecoenergia.model.CarbonCalculator;
import com.example.ecoenergia.model.Consumption;
import com.example.ecoenergia.model.EnergyCalculator;
import com.example.ecoenergia.model.PointsManager;
import com.example.ecoenergia.model.SavingTip;
import com.example.ecoenergia.model.Goal;
import com.example.ecoenergia.model.GoalCalculator;
import com.example.ecoenergia.model.SavingTipsManager;
import org.junit.Test;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.Collections;
import static org.junit.Assert.*;

public class CalculationsTest {
    @Test
    public void estimatedConsumption() {
        assertEquals(6, EnergyCalculator.calcularKwh(2000, 180), 0.000001);
        assertEquals(0.005, EnergyCalculator.calcularKwh(10, 30), 0.000001);
    }

    @Test(expected = IllegalArgumentException.class)
    public void invalidPower() {
        EnergyCalculator.calcularKwh(-10, 30);
    }

    @Test
    public void historyDateFilter() {
        Consumption a = new Consumption("1", "Luz", "Iluminação", 1, "2026-12-03", 0);
        Consumption b = new Consumption("2", "Luz", "Iluminação", 2, "2026-12-02", 0);
        java.time.LocalDate dia = java.time.LocalDate.of(2026, 12, 3);
        assertEquals(1, EnergyCalculator.filtrarPorDatas(Arrays.asList(a, b), dia, dia).size());
    }

    @Test
    public void monthlyConsumption() {
        Consumption atual = new Consumption("1", "Luz", "Iluminação", 100, "03/12/2026", 0);
        Consumption anterior = new Consumption("2", "Luz", "Iluminação", 50, "30/11/2026", 0);
        assertEquals(100, EnergyCalculator.calcularConsumo(Arrays.asList(atual, anterior), YearMonth.of(2026, 12)), 0.001);
        assertArrayEquals(new float[]{0, 0, 50, 100}, EnergyCalculator.calcularHistorico(Arrays.asList(atual, anterior), YearMonth.of(2026, 12)), 0.001f);
    }

    @Test
    public void costAndEmissions() {
        assertEquals(21, EnergyCalculator.calcularCusto(100, 0.21), 0.001);
        assertEquals(17.4, CarbonCalculator.calcularEmissoes(100, 0.174), 0.001);
        assertEquals(120, CarbonCalculator.calcularKmCarro(23.04));
    }

    @Test
    public void emptyDataAndInvalidDate() {
        assertTrue(EnergyCalculator.calcularPercentagens(Collections.emptyList(), YearMonth.of(2026, 12)).isEmpty());
        assertNull(EnergyCalculator.parseDate("31/02/2026"));
    }

    @Test
    public void pointsNotDuplicated() {
        PointsManager manager = new PointsManager();
        manager.carregar(25, new java.util.HashSet<>(Arrays.asList("tip_d1", "tip_d1")));
        assertTrue(manager.concluido("tip_d1"));
        assertFalse(manager.concluido("tip_d2"));
        assertEquals(25, manager.getPontosVerdes());
        manager.reset();
        assertFalse(manager.concluido("tip_d1"));
    }

    @Test public void goals() {
        Consumption a = new Consumption("1","AC","Climatização",100,"2026-10-10",0);
        Consumption b = new Consumption("2","AC","Climatização",80,"2026-11-10",0);
        java.util.List<Consumption> lista = Arrays.asList(a,b);
        YearMonth dezembro = YearMonth.of(2026,12);
        assertTrue(GoalCalculator.cumprida(new Goal("2026-11","reducao",20,0.21),lista,dezembro));
        assertFalse(GoalCalculator.cumprida(new Goal("2026-11","reducao",21,0.21),lista,dezembro));
        assertTrue(GoalCalculator.cumprida(new Goal("2026-11","euros",17,0.21),lista,dezembro));
        assertTrue(GoalCalculator.cumprida(new Goal("2026-11","kwh",80,0.21),lista,dezembro));
        assertFalse(GoalCalculator.cumprida(new Goal("2026-12","kwh",100,0.21),lista,dezembro));
        assertFalse(GoalCalculator.cumprida(new Goal("2026-09","kwh",100,0.21),lista,dezembro));
        assertFalse(GoalCalculator.cumprida(new Goal("2026-10","reducao",10,0.21),lista,dezembro));
        assertFalse(GoalCalculator.valido("reducao",101));
    }
    @Test public void badgesAndTips() {
        assertEquals("Sem medalha",PointsManager.medalha(49));
        assertEquals("Eco Iniciante",PointsManager.medalha(50));
        assertEquals("Eco Consciente",PointsManager.medalha(200));
        assertEquals("Eco Especialista",PointsManager.medalha(500));
        assertEquals("Eco Mestre",PointsManager.medalha(1000));
        Consumption c=new Consumption("1","Ar condicionado","Climatização",100,"2026-12-10",0);
        java.util.List<SavingTip> dicas=new SavingTipsManager().personalizar(Collections.singletonList(c),0.21,YearMonth.of(2026,12));
        assertTrue(dicas.stream().anyMatch(d -> d.getId().equals("d2")));
        assertFalse(dicas.stream().anyMatch(d -> d.getId().equals("d7")));
        assertEquals(2.1,dicas.get(0).getPoupancaEstimadaEuros(),0.001);
    }

    @Test
    public void reductionGoalsRequireAReachablePositiveLimit() {
        YearMonth dezembro = YearMonth.of(2026, 12);
        Consumption anterior = new Consumption("1", "LED", "Iluminação", 0.000000001, "2026-10-10", 0);
        Consumption atual = new Consumption("2", "LED", "Iluminação", 0.0000000005, "2026-11-10", 0);
        java.util.List<Consumption> lista = Arrays.asList(anterior, atual);

        assertTrue(GoalCalculator.valido("reducao", 99.99));
        assertFalse(GoalCalculator.valido("reducao", 100));
        assertTrue(GoalCalculator.cumprida(new Goal("2026-11", "reducao", 50, 0.21), lista, dezembro));
        assertFalse(GoalCalculator.cumprida(new Goal("2026-11", "reducao", 99.99, 0.21), lista, dezembro));
        assertFalse(GoalCalculator.cumprida(new Goal("2026-11", "reducao", 100, 0.21), lista, dezembro));
    }

    @Test public void periodChart() {
        java.time.LocalDate hoje=java.time.LocalDate.of(2026,12,10);
        Consumption a=new Consumption("1","AC","Climatização",5,"2026-12-10",0);
        Consumption b=new Consumption("2","AC","Climatização",2,"2026-12-09",0);
        java.util.List<Consumption> lista=Arrays.asList(a,b);
        assertArrayEquals(new float[]{5},com.example.ecoenergia.model.HistoryCalculator.agrupar(lista,0,hoje),0.001f);
        assertArrayEquals(new float[]{0,0,2,5,0,0,0},com.example.ecoenergia.model.HistoryCalculator.agrupar(lista,1,hoje),0.001f);
        assertArrayEquals(new float[]{0,7,0,0,0},com.example.ecoenergia.model.HistoryCalculator.agrupar(lista,2,hoje),0.001f);
        assertEquals(7,com.example.ecoenergia.model.HistoryCalculator.agrupar(lista,3,hoje)[11],0.001);
    }
}
