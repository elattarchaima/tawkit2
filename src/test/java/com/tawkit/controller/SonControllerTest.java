package com.tawkit.controller;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tawkit.model.OptionsTawkit;
import java.util.Map;
import javax.swing.JCheckBox;
import org.junit.jupiter.api.Test;

class SonControllerTest {

    @Test
    void activationPrincipaleSelectionneToutesLesPrieres() {
        JCheckBox[] cases = cases(false);
        SonController.syncPrieres(cases, true, true);
        for (JCheckBox casePrivee : cases) {
            assertTrue(casePrivee.isEnabled());
            assertTrue(casePrivee.isSelected());
        }
    }

    @Test
    void desactivationPrincipaleVideEtDesactiveToutesLesPrieres() {
        JCheckBox[] cases = cases(true);
        SonController.syncPrieres(cases, false, false);
        for (JCheckBox casePrivee : cases) {
            assertFalse(casePrivee.isEnabled());
            assertFalse(casePrivee.isSelected());
        }
    }

    @Test
    void preferencesManquantesNeSelectionnentPasToutesLesPrieresAuDemarrage() {
        OptionsTawkit o = OptionsTawkit.depuis(Map.of("son.actif", "true"));
        assertTrue(o.isSonActif());
        for (int i = 0; i < 5; i++) {
            assertFalse(o.isSonPriere(i));
        }
    }

    @Test
    void preferencesIndividuellesSauvegardeesSontRestaurees() {
        OptionsTawkit o = new OptionsTawkit();
        o.setSonActif(true);
        o.setSonPriere(0, true);
        o.setSonPriere(3, true);

        OptionsTawkit relu = OptionsTawkit.depuis(o.versMap());
        assertTrue(relu.isSonActif());
        assertTrue(relu.isSonPriere(0));
        assertFalse(relu.isSonPriere(1));
        assertFalse(relu.isSonPriere(2));
        assertTrue(relu.isSonPriere(3));
        assertFalse(relu.isSonPriere(4));
    }

    private static JCheckBox[] cases(boolean selectionnees) {
        JCheckBox[] cases = new JCheckBox[5];
        for (int i = 0; i < cases.length; i++) {
            cases[i] = new JCheckBox();
            cases[i].setSelected(selectionnees);
        }
        return cases;
    }
}
