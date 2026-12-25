package com.tawkit.controller;

import com.tawkit.util.I18n;
import com.tawkit.view.Theme;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

/** Tableau simple (une ligne par objet) utilisé par les pages Horaires et Messages. */
final class Tableau<T> extends JScrollPane {

    private final List<T> lignes = new ArrayList<>();
    private final JTable table;
    private final Modele modele;

    @SafeVarargs
    Tableau(String vide, String[] titres, int[] largeurs, Function<T, String>... colonnes) {
        modele = new Modele(titres, colonnes);
        table = new JTable(modele);
        table.setName("table");
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setFont(Theme.police(Font.BOLD, 13));
        DefaultTableCellRenderer rendu = new DefaultTableCellRenderer();
        rendu.setHorizontalAlignment(I18n.droiteAGauche() ? SwingConstants.RIGHT : SwingConstants.LEFT);
        table.setDefaultRenderer(Object.class, rendu);
        for (int i = 0; i < largeurs.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        }
        setViewportView(table);
        getViewport().setBackground(Theme.ADMIN_BARRE);
        setPreferredSize(new Dimension(600, 300));
        setMinimumSize(new Dimension(300, 200));
        JLabel texteVide = new JLabel(vide, SwingConstants.CENTER);
        texteVide.setForeground(Theme.ADMIN_GRIS);
        table.setLayout(new java.awt.BorderLayout());
        table.add(texteVide);
        modele.addTableModelListener(e -> texteVide.setVisible(lignes.isEmpty()));
        OutilsPage.orienter(this);
    }

    void remplir(List<T> elements) {
        lignes.clear();
        lignes.addAll(elements);
        modele.fireTableDataChanged();
    }

    T selection() {
        int i = table.getSelectedRow();
        return i < 0 || i >= lignes.size() ? null : lignes.get(table.convertRowIndexToModel(i));
    }

    void viderSelection() {
        table.clearSelection();
    }

    JTable table() {
        return table;
    }

    /** Appelé quand l'utilisateur clique sur une ligne. */
    void quandSelection(java.util.function.Consumer<T> action) {
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                T choisi = selection();
                if (choisi != null) {
                    action.accept(choisi);
                }
            }
        });
    }

    private final class Modele extends AbstractTableModel {
        private final String[] titres;
        private final Function<T, String>[] colonnes;

        Modele(String[] titres, Function<T, String>[] colonnes) {
            this.titres = titres;
            this.colonnes = colonnes;
        }

        @Override public int getRowCount() { return lignes.size(); }
        @Override public int getColumnCount() { return titres.length; }
        @Override public String getColumnName(int c) { return titres[c]; }
        @Override public Object getValueAt(int r, int c) { return colonnes[c].apply(lignes.get(r)); }
    }
}
