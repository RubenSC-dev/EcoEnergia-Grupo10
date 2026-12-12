package com.example.ecoenergia;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class SettingsActivityTest {
    @Test
    public void definicoesMantemPrecisaoNoFormulario() {
        assertEquals("0,2135", SettingsActivity.formatarDecimal(0.2135));
        assertEquals("0,17425", SettingsActivity.formatarDecimal(0.17425));
        assertEquals("0,00000001", SettingsActivity.formatarDecimal(0.00000001));
    }
}
