package com.example.ecoenergia.view;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;

public class BarChartViewTest {
    @Test
    public void rotulosDistinguemConsumosPequenos() {
        assertArrayEquals(new String[]{"0,003", "0,002", "0,001", "0"}, BarChartView.rotulosEixo(0.003));
        assertArrayEquals(new String[]{"3E-8", "2E-8", "1E-8", "0"}, BarChartView.rotulosEixo(0.00000003));
    }
}
