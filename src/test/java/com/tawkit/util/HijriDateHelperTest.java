package com.tawkit.util;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class HijriDateHelperTest {

    @Test
    void convertitUneDateGregorienneEnDateHijriLisible() {
        String hijri = HijriDateHelper.toHijriDate(LocalDate.of(2026, 6, 15));
        assertNotNull(hijri);
        assertFalse(hijri.isBlank());
        assertTrue(hijri.split(" ").length >= 3);
    }

    @Test
    void refuseUneDateNulle() {
        assertThrows(IllegalArgumentException.class, () -> HijriDateHelper.toHijriDate(null));
    }
}
