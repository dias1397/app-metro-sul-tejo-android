package com.diasjoao.metrosultejo.data.tariffs;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TariffPriceFormatterTest {

    @Test
    public void formatsCommaAndDotDecimalInputsAsPortugueseEuro() {
        assertEquals("0,85 €", TariffPriceFormatter.format("0,85 €"));
        assertEquals("0,75 €", TariffPriceFormatter.format("0.75 €"));
        assertEquals("16,75 €", TariffPriceFormatter.format("16.75 €"));
        assertEquals("9,00 €", TariffPriceFormatter.format("9 €"));
    }

    @Test
    public void leavesFreeTariffLabelUnchanged() {
        assertEquals("Gratuito", TariffPriceFormatter.format("Gratuito"));
    }
}
