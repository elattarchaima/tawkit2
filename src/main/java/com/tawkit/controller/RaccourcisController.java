package com.tawkit.controller;

import com.tawkit.util.I18n;

/** Page « Raccourcis » : clavier et souris. */
public class RaccourcisController extends OutilsPage.Colonne {

    public RaccourcisController() {
        super(10);
        ajouter(OutilsPage.titre(I18n.t("raccourcis.01")));
        for (int i = 2; i <= 8; i++) {
            ajouter(OutilsPage.zoneTexte(I18n.t("raccourcis.0" + i)));
        }
    }
}
