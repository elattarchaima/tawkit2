package com.tawkit.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ArabicDateHelperTest {

    @Test
    void dateGregorienneAvecMoisMarocains() {
        LocalDate d = LocalDate.of(2026, 12, 7);   // un lundi
        assertEquals("الإثنين 7 دجنبر 2026 م", ArabicDateHelper.gregorien(d, true, true));
        assertEquals("7 دجنبر 2026 م", ArabicDateHelper.gregorien(d, false, true));
        assertEquals("الإثنين", ArabicDateHelper.gregorien(d, true, false));
        assertEquals("", ArabicDateHelper.gregorien(d, false, false));
        assertEquals("1 غشت 2026 م", ArabicDateHelper.gregorien(LocalDate.of(2026, 8, 1), false, true));
    }

    @Test
    void dateHegirienneEnArabe() {
        String h = ArabicDateHelper.hegirien(LocalDate.of(2026, 12, 7));
        assertTrue(h.endsWith(" هـ"), h);
        assertTrue(h.contains("1448"), h);
    }

    @Test
    void nomArabeDesVilles() {
        assertEquals("الحسيمة", ArabicDateHelper.ville("Al Hoceima"));
        assertEquals("الحسيمة", ArabicDateHelper.ville("  al-hoceima "));
        assertEquals("فاس", ArabicDateHelper.ville("Fès"));
        assertEquals("الرباط", ArabicDateHelper.ville("RABAT"));
        assertEquals("Bruxelles", ArabicDateHelper.ville("Bruxelles"));   // ville inconnue : nom saisi
        assertEquals("", ArabicDateHelper.ville(null));
    }
}
