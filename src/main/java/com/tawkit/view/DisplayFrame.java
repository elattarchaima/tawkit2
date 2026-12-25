package com.tawkit.view;

import com.tawkit.model.DisplaySettings;
import com.tawkit.model.Message;
import com.tawkit.util.I18n;
import com.tawkit.util.TexteBilingue;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Écran des fidèles (style Tawkit) dessiné entièrement en Java2D :
 * dates, nom de la mosquée, grande horloge, compte à rebours, cartes des prières,
 * bandeau des messages, cadre « Prière en cours » et écran noir.
 * Le contrôleur ({@code DisplayController}) appelle les méthodes publiques ; tout est redessiné
 * à l'échelle de la fenêtre (720p, 1080p…).
 */
public class DisplayFrame extends JPanel {

    /** Indice de la carte Chourouk (masquée si l'heure n'est pas saisie ou l'option désactivée). */
    public static final int CARTE_CHOUROUK = 1;

    // ----- Réglages et couleurs -----
    private DisplaySettings currentSettings = new DisplaySettings();
    private Color bgColor = Theme.DARK_GREEN;
    private Color textColor = Theme.WHITE;
    private Color highlightColor = Theme.GOLD;
    private Color surface = new Color(255, 255, 255, 26);
    private BufferedImage imageFond;
    private String cheminImageFond = "";
    private boolean arabe = false;

    // ----- Textes affichés -----
    private String combinedDate = "";
    private boolean combinedVisible = false;
    private String arabicDate = "";
    private String mosque = "";
    private boolean mosqueVisible = false;
    private String ville = "";
    private boolean villeVisible = false;
    private String clockMain = "--:--";
    private String clockSeconds = "--";
    private String clockPeriod = "";
    private String nextText = "";
    private String countdown = "--:--";
    private boolean countdownVisible = true;
    private String nextArabic = "";

    // ----- Cartes -----
    private final String[] cardNames = {"Fajr", "Chourouk", "Dohr", "Asr", "Maghrib", "Icha"};
    private final String[] cardTimes = {"--:--", "--:--", "--:--", "--:--", "--:--", "--:--"};
    private final String[] cardIqama = {"", "", "", "", "", ""};
    private boolean chouroukVisible = false;
    private int highlightedIndex = -1;

    // ----- Messages -----
    private String messageHeader = "";
    private String messageText = "";
    private boolean messageVisible = false;
    private boolean tickerMode = false;
    private double tickerOffset = Double.NaN;
    private final Timer tickerTimer;
    private Rectangle2D zoneBandeau = new Rectangle2D.Double();

    // ----- Prière en cours / adhkar / écran noir -----
    private boolean prayerMode = false;
    private String prayerClock = "";
    private String prayerTitle = "";
    private String prayerArabicDua = "";
    private String prayerFrenchDua = "";
    private String prayerRemaining = "";
    private boolean blackMode = false;
    private boolean iqamaMode = false;
    private String iqamaClock = "";
    private String iqamaTitre = "";
    private String iqamaLibelle = "";
    private String iqamaCompte = "";
    private String iqamaDua = "";
    private String iqamaSource = "";
    private String blackClock = "";

    private Runnable onAdminAction;
    private boolean survolMenu = false;
    private final BarreAdhan barreAdhan = new BarreAdhan();
    /** Bouton « Commencer la prière » : visible seulement pendant l'attente de l'iqama. */
    private final javax.swing.JButton btnCommencer = boutonCommencer();
    private Runnable onCommencerPriere;
    private double hautBarreAdhan = 120;
    private final Rectangle2D zoneMenu = new Rectangle2D.Double();

    public DisplayFrame() {
        setLayout(null);
        add(barreAdhan);
        add(btnCommencer);
        setOpaque(true);
        setBackground(Theme.DARK_GREEN);
        setFocusable(true);
        // Bandeau défilant : environ 110 pixels par seconde
        tickerTimer = new Timer(30, e -> {
            if (tickerMode && messageVisible && !prayerMode && !blackMode) {
                tickerOffset -= 3.3;
                repaint((int) zoneBandeau.getX(), (int) zoneBandeau.getY(),
                        (int) zoneBandeau.getWidth() + 1, (int) zoneBandeau.getHeight() + 1);
            }
        });
        // Bouton ☰ (en haut à gauche) : ouvre le panneau d'administration
        MouseAdapter souris = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (zoneMenu.contains(e.getPoint()) && onAdminAction != null && !blackMode) {
                    onAdminAction.run();
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                boolean dessus = zoneMenu.contains(e.getPoint());
                if (dessus != survolMenu) {
                    survolMenu = dessus;
                    setCursor(Cursor.getPredefinedCursor(dessus ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                    repaint();
                }
            }
        };
        addMouseListener(souris);
        addMouseMotionListener(souris);
    }

    public void setOnAdminAction(Runnable onAdminAction) {
        this.onAdminAction = onAdminAction;
    }

    /** Action du bouton « Commencer la prière » (l'imam a commencé avant l'heure de l'iqama). */
    public void setOnCommencerPriere(Runnable action) {
        this.onCommencerPriere = action;
    }

    /** Bouton doré, centré en bas de l'écran d'attente de l'iqama. */
    private javax.swing.JButton boutonCommencer() {
        javax.swing.JButton b = new javax.swing.JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? Theme.GOLD.brighter() : Theme.GOLD);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setName("btnCommencerPriere");
        b.setFocusable(false);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setRolloverEnabled(true);
        b.setForeground(Theme.DARK_GREEN);
        b.setFont(Theme.police(Font.BOLD, 18));
        b.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 26, 10, 26));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setVisible(false);
        b.addActionListener(e -> {
            if (onCommencerPriere != null) {
                onCommencerPriere.run();
            }
        });
        return b;
    }

    /** Place le bouton « Commencer la prière » au-dessus du bas de l'écran. */
    private void placerBoutonCommencer(double bas) {
        btnCommencer.setText("▶  " + I18n.t("d.commencerPriere"));
        java.awt.Dimension d = btnCommencer.getPreferredSize();
        int x = (getWidth() - d.width) / 2;
        int y = (int) bas - d.height;
        if (btnCommencer.getX() != x || btnCommencer.getY() != y || btnCommencer.getWidth() != d.width) {
            btnCommencer.setBounds(x, y, d.width, d.height);
        }
    }

    /** Actions des boutons de la barre de l'adhan : arrêter, baisser / monter le volume. */
    public void setActionsAdhan(Runnable arreter, java.util.function.IntConsumer volume) {
        barreAdhan.arreter = arreter;
        barreAdhan.volume = volume;
    }

    /** Affiche la barre « Adhan en cours » avec ■ Arrêter et le volume. */
    public void montrerAdhan(String titre, int volume) {
        barreAdhan.titre.setText(titre);
        barreAdhan.majVolume(volume);
        barreAdhan.setVisible(true);
        placerBarreAdhan();
    }

    public void cacherAdhan() {
        barreAdhan.setVisible(false);
        repaint();
    }

    public void majVolumeAdhan(int volume) {
        barreAdhan.majVolume(volume);
        placerBarreAdhan();
    }

    public boolean barreAdhanVisible() {
        return barreAdhan.isVisible();
    }

    private void placerBarreAdhan() {
        java.awt.Dimension d = barreAdhan.getPreferredSize();
        barreAdhan.setBounds((getWidth() - d.width) / 2, (int) hautBarreAdhan, d.width, d.height);
        barreAdhan.revalidate();
        repaint();
    }

    /** Arrête l'animation du bandeau (changement d'écran). */
    public void arreter() {
        tickerTimer.stop();
    }

    // =====================================================================
    // Méthodes appelées par le contrôleur
    // =====================================================================

    /** Applique l'ensemble des réglages d'apparence (thème, couleurs, image, taille). */
    public void applyDisplaySettings(DisplaySettings settings) {
        this.currentSettings = settings == null ? new DisplaySettings() : settings;
        boolean clair = "CLAIR".equalsIgnoreCase(currentSettings.getTheme());
        Color defaultBg = clair ? new Color(0xF5F5F5) : Theme.DARK_GREEN;
        Color defaultText = clair ? new Color(0x222222) : Theme.WHITE;
        Color defaultHighlight = clair ? new Color(0x16A085) : Theme.GOLD;
        bgColor = Theme.parseColor(currentSettings.getBackgroundColor(), defaultBg);
        textColor = Theme.parseColor(currentSettings.getTextColor(), defaultText);
        highlightColor = Theme.parseColor(currentSettings.getHighlightColor(), defaultHighlight);
        surface = Theme.surface(currentSettings);
        chargerImageFond(currentSettings.getBackgroundImage());
        repaint();
    }

    private void chargerImageFond(String chemin) {
        String p = chemin == null ? "" : chemin.trim();
        if (p.equals(cheminImageFond)) {
            return;
        }
        cheminImageFond = p;
        imageFond = null;
        if (!p.isEmpty() && Files.isRegularFile(Path.of(p))) {
            try {
                imageFond = ImageIO.read(Path.of(p).toFile());
            } catch (Exception e) {
                System.err.println("Image de fond illisible : " + e.getMessage());
            }
        }
    }

    public void showNormalMode() {
        prayerMode = false;
        iqamaMode = false;
        btnCommencer.setVisible(false);
        repaint();
    }

    /** Attente de l'iqama : heure, nom de la prière, « Temps restant avant l'iqama », grand compte à rebours. */
    public void showIqamaMode(String clockText, String titre, String libelle, String compte) {
        showIqamaMode(clockText, titre, libelle, compte, "", "");
    }

    /** Idem, avec l'invocation après l'adhan (une seule langue) et sa source sous le compte à rebours. */
    public void showIqamaMode(String clockText, String titre, String libelle, String compte,
                              String invocation, String source) {
        prayerMode = false;
        iqamaMode = true;
        iqamaClock = texte(clockText);
        iqamaTitre = texte(titre);
        iqamaLibelle = texte(libelle);
        iqamaCompte = texte(compte);
        iqamaDua = texte(invocation);
        iqamaSource = texte(source);
        btnCommencer.setVisible(true);
        repaint();
    }

    public void showPrayerMode(String clockText, String title, String arabicDua,
                               String frenchDua, String remainingText, double progress) {
        prayerMode = true;
        iqamaMode = false;
        btnCommencer.setVisible(false);
        prayerClock = texte(clockText);
        prayerTitle = texte(title);
        prayerArabicDua = texte(arabicDua);
        prayerFrenchDua = texte(frenchDua);
        prayerRemaining = texte(remainingText);
        repaint();
    }

    /** Date en arabe (grégorienne et/ou hégirienne), masquée si le texte est vide. */
    public void setArabicDates(String text) {
        arabicDate = texte(text).trim();
        repaint();
    }

    public void setVille(String villeFrancais, String villeArabe) {
        villeVisible = villeFrancais != null && !villeFrancais.isBlank();
        ville = villeVisible ? I18n.t("d.ville", villeFrancais.trim(), villeArabe) : "";
        repaint();
    }

    public void setMosque(String text, boolean visible) {
        mosque = texte(text);
        mosqueVisible = visible && !mosque.isBlank();
        repaint();
    }

    public void setDates(String gregorian, boolean showGregorian, String hijri, boolean showHijri) {
        boolean hasGreg = showGregorian && gregorian != null && !gregorian.isBlank();
        boolean hasHijri = showHijri && hijri != null && !hijri.isBlank();
        if (hasGreg && hasHijri) {
            combinedDate = hijri + "  •  " + gregorian;
        } else if (hasHijri) {
            combinedDate = hijri;
        } else if (hasGreg) {
            combinedDate = gregorian;
        } else {
            combinedDate = "";
        }
        combinedVisible = !combinedDate.isEmpty();
        repaint();
    }

    public void setClock(String text) {
        if (text == null || text.isBlank()) {
            clockMain = "--:--";
            clockSeconds = "--";
            clockPeriod = "";
        } else {
            String[] parts = text.trim().split("\\s+", 2);
            String hms = parts[0];
            clockPeriod = parts.length > 1 ? parts[1] : "";
            int lastColon = hms.lastIndexOf(':');
            if (lastColon > 0) {
                clockMain = hms.substring(0, lastColon);
                clockSeconds = hms.substring(lastColon + 1);
            } else {
                clockMain = hms;
                clockSeconds = "";
            }
        }
        repaint();
    }

    /** Texte arabe sous le compte à rebours (ex. « المتبقي للظهر »). */
    public void setNextArabic(String text) {
        nextArabic = texte(text);
        repaint();
    }

    /** Écran noir pendant la prière, avec l'heure si demandé (texte vide = pas d'heure). */
    public void showBlackMode(String clockText) {
        blackMode = true;
        btnCommencer.setVisible(false);
        blackClock = texte(clockText);
        repaint();
    }

    public void hideBlackMode() {
        if (blackMode) {
            blackMode = false;
            repaint();
        }
    }

    /**
     * Interface en arabe : cartes de droite à gauche (Fajr à droite), noms en arabe seulement,
     * date en arabe seulement (la ligne en français est masquée).
     */
    public void setArabe(boolean arabe) {
        this.arabe = arabe;
        repaint();
    }

    /** Affiche ou masque la carte Chourouk. */
    public void setChouroukVisible(boolean visible) {
        chouroukVisible = visible;
        repaint();
    }

    /** Minutes d'iqama affichées en haut de chaque carte (ex. « 10’ »), une valeur par carte. */
    public void setIqamaTexts(List<String> textes) {
        for (int i = 0; i < cardIqama.length && i < textes.size(); i++) {
            cardIqama[i] = texte(textes.get(i));
        }
        repaint();
    }

    /** Bandeau : texte fixe (sur plusieurs lignes) ou texte défilant. */
    public void setTicker(boolean defilant) {
        if (tickerMode != defilant) {
            tickerMode = defilant;
            tickerOffset = Double.NaN;
            majAnimationBandeau();
            repaint();
        }
    }

    public void setNext(String text, String countdownText, boolean showCountdown) {
        nextText = texte(text);
        countdown = countdownText == null || countdownText.isBlank() ? "--:--" : countdownText;
        countdownVisible = showCountdown;
        repaint();
    }

    /** Affiche un message ; null ou showMessages=false masque le bandeau (EF-D25). */
    public void setMessage(String typeLabel, Message message, boolean showMessages) {
        boolean visible = showMessages && message != null;
        String header = "";
        String corps = "";
        if (visible) {
            header = texte(typeLabel);
            String source = TexteBilingue.source(message.getSource());
            if (!source.isBlank()) {
                header = header + " · " + source;
            }
            corps = TexteBilingue.pourLangue(message.getText());   // une seule langue à l'écran
        }
        if (!corps.equals(messageText)) {
            tickerOffset = Double.NaN;   // nouveau message : le bandeau repart de la droite
        }
        messageHeader = header;
        messageText = corps;
        messageVisible = visible;
        majAnimationBandeau();
        repaint();
    }

    private void majAnimationBandeau() {
        if (tickerMode && messageVisible) {
            if (!tickerTimer.isRunning()) {
                tickerTimer.start();
            }
        } else {
            tickerTimer.stop();
        }
    }

    public void showPrayers(List<String> names, List<String> times) {
        for (int i = 0; i < cardNames.length && i < names.size() && i < times.size(); i++) {
            cardNames[i] = texte(names.get(i));
            cardTimes[i] = texte(times.get(i));
        }
        repaint();
    }

    public void highlight(int index) {
        highlightedIndex = index;
        repaint();
    }

    // =====================================================================
    // Dessin
    // =====================================================================

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        double w = getWidth();
        double h = getHeight();

        if (blackMode) {
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, (int) w, (int) h);
            if (!blackClock.isBlank()) {
                dessinerCentre(g, blackClock, Theme.police(Font.BOLD, 0.16 * h), new Color(0x8a8a8a), w / 2, h / 2 - 0.08 * h);
            }
            g.dispose();
            return;
        }

        dessinerFond(g, w, h);

        double hs = Math.max(h, 520);
        double ws = Math.max(w, 840);
        double f = facteurTaille();
        double marge = Math.max(18, ws * 0.025);

        // ----- ☰ -----
        // ☰ en haut à gauche ; en arabe en haut à droite (sens de lecture)
        zoneMenu.setRect(arabe ? w - marge * 0.6 - 44 : marge * 0.6, marge * 0.5, 44, 40);
        dessinerMenu(g);

        // ----- Haut : dates et mosquée -----
        double y = hs * 0.018;
        if (combinedVisible && !arabe) {
            y += dessinerCentre(g, combinedDate, Theme.police(Font.BOLD, 0.036 * hs * f), highlightColor, w / 2, y);
        }
        if (!arabicDate.isEmpty()) {
            y += dessinerCentre(g, arabicDate, Theme.police(Font.BOLD, 0.033 * hs * f), highlightColor, w / 2, y);
        }
        if (mosqueVisible) {
            y += dessinerCentre(g, mosque, Theme.police(Font.BOLD, 0.032 * hs * f), textColor, w / 2, y);
        }
        double hautFin = y + hs * 0.012;
        if (Math.abs(hautFin - hautBarreAdhan) > 1 || barreAdhan.getX() != (int) ((w - barreAdhan.getWidth()) / 2)) {
            hautBarreAdhan = hautFin;
            if (barreAdhan.isVisible()) {
                java.awt.EventQueue.invokeLater(this::placerBarreAdhan);
            }
        }

        // ----- Bas : ville, cartes, messages (masqués pendant la prière) -----
        double bas = h - marge * 0.8;
        if (!prayerMode && !iqamaMode) {
            bas = dessinerBas(g, w, hs, f, marge, bas);
        }

        // ----- Centre -----
        if (iqamaMode) {
            // Le bouton « Commencer la prière » prend le bas ; le compte à rebours reste au-dessus
            double basBouton = h - marge * 0.8;
            placerBoutonCommencer(basBouton);
            dessinerIqama(g, w, hs, f, hautFin, basBouton - btnCommencer.getPreferredSize().height - hs * 0.015);
        } else if (prayerMode) {
            dessinerCadrePriere(g, w, hs, f, hautFin, h - marge * 0.8);
        } else {
            dessinerCentreNormal(g, w, hs, ws, f, marge, hautFin, bas);
        }
        g.dispose();
    }

    private double facteurTaille() {
        String t = currentSettings.getFontSize();
        if (t == null) {
            return 1.0;
        }
        return switch (t.toUpperCase()) {
            case "PETIT" -> 0.82;
            case "GRAND" -> 1.18;
            default -> 1.0;
        };
    }

    private void dessinerFond(Graphics2D g, double w, double h) {
        g.setColor(bgColor);
        g.fillRect(0, 0, (int) w + 1, (int) h + 1);
        if (imageFond != null) {
            // image « cover » : remplit tout l'écran sans être déformée
            double echelle = Math.max(w / imageFond.getWidth(), h / imageFond.getHeight());
            int iw = (int) Math.ceil(imageFond.getWidth() * echelle);
            int ih = (int) Math.ceil(imageFond.getHeight() * echelle);
            g.drawImage(imageFond.getScaledInstance(iw, ih, Image.SCALE_FAST), (int) ((w - iw) / 2), (int) ((h - ih) / 2), null);
            g.setColor(Theme.alpha(bgColor, 0.58));
            g.fillRect(0, 0, (int) w + 1, (int) h + 1);
        }
        // Motif géométrique islamique discret (étoiles à 8 branches)
        boolean clair = "CLAIR".equalsIgnoreCase(currentSettings.getTheme());
        g.setColor(clair ? new Color(0, 0, 0, 12) : new Color(255, 255, 255, 14));
        g.setStroke(new BasicStroke(1.1f));
        double cell = 92;
        double r = cell * 0.34;
        for (double cy = cell / 2; cy < h + cell; cy += cell) {
            for (double cx = cell / 2; cx < w + cell; cx += cell) {
                g.draw(octogramme(cx, cy, r));
            }
        }
    }

    private static Shape octogramme(double cx, double cy, double r) {
        Path2D p = new Path2D.Double();
        double inner = r * 0.45;
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI / 8.0;
            double rayon = (i % 2 == 0) ? r : inner;
            double x = cx + Math.cos(angle) * rayon;
            double y = cy + Math.sin(angle) * rayon;
            if (i == 0) {
                p.moveTo(x, y);
            } else {
                p.lineTo(x, y);
            }
        }
        p.closePath();
        return p;
    }

    private void dessinerMenu(Graphics2D g) {
        double x = zoneMenu.getX() + 10;
        double y = zoneMenu.getY() + 11;
        g.setColor(survolMenu ? highlightColor : Theme.alpha(textColor, 0.8));
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 3; i++) {
            g.draw(new java.awt.geom.Line2D.Double(x, y + i * 8, x + 22, y + i * 8));
        }
    }

    /** Ville, cartes et messages, de bas en haut. Retourne le haut de la zone occupée. */
    private double dessinerBas(Graphics2D g, double w, double hs, double f, double marge, double bas) {
        double largeur = w - 2 * marge;
        // 1. Bandeau des messages
        if (messageVisible) {
            Font fEntete = Theme.police(Font.BOLD, 0.024 * hs * f);
            Font fTexte = Theme.police(Font.PLAIN, Math.max(11, 0.030 * hs * f));
            FontRenderContext frc = g.getFontRenderContext();
            double hEntete = messageHeader.isEmpty() ? 0 : hauteurLigne(fEntete, frc);
            double hTexte;
            List<TextLayout> lignes = List.of();
            if (tickerMode) {
                hTexte = hauteurLigne(fTexte, frc) * 1.25;
            } else {
                lignes = couperParagraphes(messageText, fTexte, frc, largeur - 60, 4);
                hTexte = hauteurLignes(lignes);
            }
            double hBarre = 20 + hEntete + 4 + hTexte;
            double yBarre = bas - hBarre;
            g.setColor(surface);
            g.fill(new RoundRectangle2D.Double(marge, yBarre, largeur, hBarre, 24, 24));
            double yy = yBarre + 10;
            if (hEntete > 0) {
                yy += dessinerCentre(g, messageHeader, fEntete, highlightColor, w / 2, yy) + 4;
            }
            if (tickerMode) {
                dessinerBandeau(g, fTexte, marge + 20, yy, largeur - 40, hTexte);
            } else {
                dessinerLignes(g, lignes, textColor, w / 2, yy);
            }
            bas = yBarre - 12;
        }
        // 2. Cartes des prières
        int n = chouroukVisible ? 6 : 5;
        double reduction = n > 5 ? 0.88 : 1.0;
        Font fBadge = Theme.police(Font.BOLD, 0.026 * hs * f * reduction);
        Font fNom = Theme.police(Font.PLAIN, 0.030 * hs * f * reduction);
        Font fHeure = Theme.police(Font.BOLD, 0.062 * hs * f * reduction);
        FontRenderContext frc = g.getFontRenderContext();
        double hCarte = 26 + hauteurLigne(fBadge, frc) + 4 + hauteurLigne(fNom, frc) + 2 + hauteurLigne(fHeure, frc) + 12;
        double ecart = 14;
        double lCarte = (largeur - ecart * (n - 1)) / n;
        double yCarte = bas - hCarte;
        int position = 0;
        for (int i = 0; i < 6; i++) {
            if (i == CARTE_CHOUROUK && !chouroukVisible) {
                continue;
            }
            int place = arabe ? n - 1 - position : position;   // en arabe : Fajr à droite
            double x = marge + place * (lCarte + ecart);
            dessinerCarte(g, i, x, yCarte, lCarte, hCarte, fBadge, fNom, fHeure);
            position++;
        }
        bas = yCarte - 10;
        // 3. Ville
        if (villeVisible) {
            Font fVille = Theme.police(Font.PLAIN, 0.024 * hs * f);
            double hv = hauteurLigne(fVille, frc);
            dessinerCentre(g, ville, fVille, Theme.alpha(textColor, 0.85), w / 2, bas - hv);
            bas -= hv + 6;
        }
        return bas;
    }

    private void dessinerCarte(Graphics2D g, int i, double x, double y, double lw, double lh,
                               Font fBadge, Font fNom, Font fHeure) {
        boolean on = i == highlightedIndex;
        RoundRectangle2D forme = new RoundRectangle2D.Double(x, y, lw, lh, 32, 32);
        g.setColor(surface);
        g.fill(forme);
        // Arc du mihrab en haut de la carte
        Path2D arc = new Path2D.Double();
        arc.moveTo(x + 6, y + 20);
        arc.quadTo(x + lw / 2, y - 4, x + lw - 6, y + 20);
        arc.lineTo(x + lw - 6, y + 24);
        arc.lineTo(x + 6, y + 24);
        arc.closePath();
        Shape ancienClip = g.getClip();
        g.clip(forme);
        g.setColor(on ? Theme.alpha(highlightColor, 0.28) : Theme.alpha(textColor, 0.12));
        g.fill(arc);
        g.setClip(ancienClip);
        if (on) {
            g.setColor(highlightColor);
            g.setStroke(new BasicStroke(3.5f));
            g.draw(new RoundRectangle2D.Double(x + 1.75, y + 1.75, lw - 3.5, lh - 3.5, 30, 30));
        }
        double cx = x + lw / 2;
        double yy = y + 22;
        String badge = cardIqama[i].isEmpty() ? (on ? "★" : "•") : cardIqama[i];
        yy += dessinerCentre(g, badge, fBadge, on ? highlightColor : Theme.alpha(textColor, 0.45), cx, yy) + 4;
        String nom = cardNames[i];   // une seule langue : celle de l'application
        yy += dessinerCentre(g, nom, fNom, on ? highlightColor : textColor, cx, yy) + 2;
        dessinerCentre(g, cardTimes[i], fHeure, textColor, cx, yy);
    }

    private void dessinerBandeau(Graphics2D g, Font police, double x, double y, double largeur, double hauteur) {
        String ligne = messageText.replace(" — ", "     ◆     ").replace('\n', ' ');
        TextLayout tl = layout(ligne, police, g.getFontRenderContext());
        double lt = tl.getAdvance();
        if (Double.isNaN(tickerOffset) || tickerOffset < -lt) {
            tickerOffset = largeur;   // repart de la droite
        }
        zoneBandeau = new Rectangle2D.Double(x, y, largeur, hauteur);
        Shape ancienClip = g.getClip();
        g.clip(zoneBandeau);
        g.setColor(textColor);
        tl.draw(g, (float) (x + tickerOffset), (float) (y + (hauteur - tl.getAscent() - tl.getDescent()) / 2 + tl.getAscent()));
        g.setClip(ancienClip);
    }

    private void dessinerCentreNormal(Graphics2D g, double w, double hs, double ws, double f,
                                      double marge, double haut, double bas) {
        double milieu = (haut + bas) / 2;
        double rayon = Math.max(58, Math.min(115, Math.min(hs * 0.145, ws * 0.09)));
        rayon = Math.min(rayon, Math.max(40, (bas - haut) / 2 - 4));

        // Anneau de gauche : croissant et mosquée
        double cxG = marge + rayon + 8;
        anneau(g, cxG, milieu, rayon, 0.06, 0.35);
        dessinerEmbleme(g, cxG, milieu, rayon * 0.62);

        // Anneau de droite : compte à rebours et prochaine prière
        if (countdownVisible) {
            double cxD = w - marge - rayon - 8;
            anneau(g, cxD, milieu, rayon, 0.08, 0.45);
            Font fCompte = Theme.police(Font.BOLD, 0.048 * hs * f);
            Font fProchaine = Theme.police(Font.PLAIN, 0.023 * hs * f);
            Font fArabe = Theme.police(Font.BOLD, 0.024 * hs * f);
            FontRenderContext frc = g.getFontRenderContext();
            List<TextLayout> lignes = couper(nextText, fProchaine, frc, rayon * 1.8, 3);
            double total = hauteurLigne(fCompte, frc) + hauteurLignes(lignes)
                    + (nextArabic.isBlank() ? 0 : hauteurLigne(fArabe, frc));
            double yy = milieu - total / 2;
            yy += dessinerCentre(g, countdown, fCompte, highlightColor, cxD, yy);
            yy += dessinerLignes(g, lignes, textColor, cxD, yy);
            if (!nextArabic.isBlank()) {
                dessinerCentre(g, nextArabic, fArabe, highlightColor, cxD, yy);
            }
        }

        // Grande horloge au centre
        Font fHeure = Theme.police(Font.BOLD, 0.185 * hs * f);
        Font fSecondes = Theme.police(Font.BOLD, 0.058 * hs * f);
        Font fPeriode = Theme.police(Font.BOLD, 0.026 * hs * f);
        Font fMarque = Theme.police(Font.PLAIN, 0.024 * hs * f);
        FontRenderContext frc = g.getFontRenderContext();
        TextLayout tlHeure = layout(clockMain, fHeure, frc);
        TextLayout tlSec = clockSeconds.isEmpty() ? null : layout(clockSeconds, fSecondes, frc);
        double lHeure = tlHeure.getAdvance();
        double lSec = tlSec == null ? 0 : tlSec.getAdvance() + 14;
        double hMarque = hauteurLigne(fMarque, frc);
        double hBloc = tlHeure.getAscent() + tlHeure.getDescent() + hMarque;
        double yHaut = milieu - hBloc / 2;
        double xHeure = w / 2 - (lHeure + lSec) / 2;
        float base = (float) (yHaut + tlHeure.getAscent());
        g.setColor(textColor);
        tlHeure.draw(g, (float) xHeure, base);
        if (tlSec != null) {
            float yHautChiffres = (float) (base - tlHeure.getAscent() * 0.72);
            tlSec.draw(g, (float) (xHeure + lHeure + 14), yHautChiffres + tlSec.getAscent());
            if (!clockPeriod.isBlank()) {
                TextLayout tlP = layout(clockPeriod, fPeriode, frc);
                g.setColor(highlightColor);
                tlP.draw(g, (float) (xHeure + lHeure + 14), yHautChiffres + tlSec.getAscent() + tlSec.getDescent() + tlP.getAscent());
            }
        }
        dessinerCentre(g, "TAWKIT DESKTOP", fMarque, Theme.alpha(textColor, 0.78), w / 2,
                yHaut + tlHeure.getAscent() + tlHeure.getDescent());
    }

    private void anneau(Graphics2D g, double cx, double cy, double r, double fond, double bord) {
        Ellipse2D cercle = new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r);
        g.setColor(Theme.alpha(highlightColor, fond));
        g.fill(cercle);
        g.setColor(Theme.alpha(highlightColor, bord));
        g.setStroke(new BasicStroke(2.5f));
        g.draw(cercle);
    }

    /** Croissant de lune et petite mosquée (dôme + minaret). */
    private void dessinerEmbleme(Graphics2D g, double cx, double cy, double r) {
        g.setColor(Theme.alpha(textColor, 0.72));
        Area croissant = new Area(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        croissant.subtract(new Area(new Ellipse2D.Double(cx - r * 0.55, cy - r * 1.05, 2 * r * 0.95, 2 * r * 0.95)));
        g.fill(croissant);
        double base = cy + r * 0.32;
        Path2D dome = new Path2D.Double();
        double dx = cx + r * 0.12;
        dome.moveTo(dx - r * 0.18, base);
        dome.lineTo(dx - r * 0.18, base - r * 0.42);
        dome.quadTo(dx, base - r * 0.78, dx + r * 0.18, base - r * 0.42);
        dome.lineTo(dx + r * 0.18, base);
        dome.closePath();
        g.fill(dome);
        g.fill(new Rectangle2D.Double(cx + r * 0.42, base - r * 0.82, r * 0.12, r * 0.82));
        Path2D pointe = new Path2D.Double();
        pointe.moveTo(cx + r * 0.42, base - r * 0.82);
        pointe.lineTo(cx + r * 0.48, base - r * 1.0);
        pointe.lineTo(cx + r * 0.54, base - r * 0.82);
        pointe.closePath();
        g.fill(pointe);
    }

    /** Écran d'attente de l'iqama (comme Tawkit) : tout est centré, le compte à rebours en très grand. */
    private void dessinerIqama(Graphics2D g, double w, double hs, double f, double haut, double bas) {
        FontRenderContext frc = g.getFontRenderContext();
        boolean avecDua = !iqamaDua.isBlank();
        double utile = Math.max(300, w * 0.84);
        Font fHeure = Theme.police(Font.PLAIN, 0.040 * hs * f);
        Font fTitre = Theme.police(Font.BOLD, (avecDua ? 0.072 : 0.085) * hs * f);
        Font fLibelle = Theme.police(Font.PLAIN, (avecDua ? 0.040 : 0.045) * hs * f);
        Font fCompte = Theme.police(Font.BOLD, (avecDua ? 0.20 : 0.26) * hs * f);
        Font fDua = Theme.police(Font.BOLD, Math.max(11, 0.040 * hs * f));
        Font fSource = Theme.police(Font.PLAIN, 0.028 * hs * f);
        List<TextLayout> dua = avecDua ? couper(iqamaDua, fDua, frc, utile, 3) : List.of();
        List<TextLayout> source = iqamaSource.isBlank() ? List.of() : couper(iqamaSource, fSource, frc, utile, 1);
        double ecart = hs * 0.02;
        double total = hauteurLigne(fHeure, frc) + hauteurLigne(fTitre, frc) + hauteurLigne(fLibelle, frc)
                + hauteurLigne(fCompte, frc) * 0.9 + 3 * ecart
                + (avecDua ? hauteurLignes(dua) + hauteurLignes(source) + 2 * ecart : 0);
        double y = haut + Math.max(0, (bas - haut - total) / 2);
        double cx = w / 2;
        y += dessinerCentre(g, iqamaClock, fHeure, Theme.alpha(textColor, 0.85), cx, y) + ecart;
        y += dessinerCentre(g, iqamaTitre, fTitre, highlightColor, cx, y) + ecart;
        y += dessinerCentre(g, iqamaLibelle, fLibelle, Theme.alpha(textColor, 0.8), cx, y) + ecart * 0.5;
        y += dessinerCentre(g, iqamaCompte, fCompte, textColor, cx, y) + ecart;
        if (avecDua) {
            // L'invocation après l'adhan, dans la langue choisie, puis sa source
            y += dessinerLignes(g, dua, textColor, cx, y) + ecart * 0.5;
            dessinerLignes(g, source, Theme.alpha(textColor, 0.7), cx, y);
        }
    }

    /** Cadre « Prière en cours » ou adhkar : horloge, titre, invocation, traduction, temps restant. */
    private void dessinerCadrePriere(Graphics2D g, double w, double hs, double f, double haut, double bas) {
        double largeur = Math.max(300, w * 0.84);
        double x = (w - largeur) / 2;
        double hauteur = Math.max(120, bas - haut);
        RoundRectangle2D cadre = new RoundRectangle2D.Double(x, haut, largeur, hauteur, 36, 36);
        g.setColor(surface);
        g.fill(cadre);
        g.setColor(highlightColor);
        g.setStroke(new BasicStroke(3f));
        g.draw(cadre);

        FontRenderContext frc = g.getFontRenderContext();
        double utile = largeur - 140;   // marge de chaque côté : le texte ne touche jamais le cadre
        // Les cartes et les annonces sont masquées : le cadre a toute la place, textes plus grands
        Font fHorloge = Theme.police(Font.BOLD, 0.060 * hs * f);
        Font fTitre = Theme.police(Font.BOLD, 0.062 * hs * f);
        Font fDua = Theme.police(Font.BOLD, Math.max(11, 0.046 * hs * f));
        Font fTrad = Theme.police(Font.PLAIN, 0.030 * hs * f);
        Font fReste = Theme.police(Font.BOLD, 0.034 * hs * f);
        List<TextLayout> titre = couper(prayerTitle, fTitre, frc, utile, 2);
        List<TextLayout> dua = couperParagraphes(prayerArabicDua, fDua, frc, utile, 5);
        List<TextLayout> trad = couperParagraphes(prayerFrenchDua, fTrad, frc, utile, 4);
        List<TextLayout> reste = couper(prayerRemaining, fReste, frc, utile, 2);
        double ecart = hs * 0.022;
        double total = hauteurLigne(fHorloge, frc) + hauteurLignes(titre) + hauteurLignes(dua)
                + hauteurLignes(trad) + hauteurLignes(reste) + 4 * ecart;
        double yy = haut + Math.max(16, (hauteur - total) / 2);
        double cx = w / 2;
        yy += dessinerCentre(g, prayerClock, fHorloge, textColor, cx, yy) + ecart;
        yy += dessinerLignes(g, titre, highlightColor, cx, yy) + ecart;
        yy += dessinerLignes(g, dua, textColor, cx, yy) + ecart;
        yy += dessinerLignes(g, trad, textColor, cx, yy) + ecart;
        dessinerLignes(g, reste, highlightColor, cx, yy);
    }

    // =====================================================================
    // Texte : arabe, droite à gauche, passage à la ligne
    // =====================================================================

    private static String texte(String s) {
        return s == null ? "" : s;
    }

    /** Vrai si le premier caractère « fort » est arabe : le texte se lit alors de droite à gauche. */
    static boolean commenceParArabe(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x0600 && c <= 0x06FF || c >= 0xFB50 && c <= 0xFEFF) {
                return true;
            }
            if (Character.isLetter(c)) {
                return false;
            }
        }
        return false;
    }

    private static AttributedString attribue(String s, Font police) {
        AttributedString as = new AttributedString(s.isEmpty() ? " " : s);
        as.addAttribute(TextAttribute.FONT, police);
        if (commenceParArabe(s)) {
            as.addAttribute(TextAttribute.RUN_DIRECTION, TextAttribute.RUN_DIRECTION_RTL);
        }
        return as;
    }

    private static TextLayout layout(String s, Font police, FontRenderContext frc) {
        return new TextLayout(attribue(s, police).getIterator(), frc);
    }

    private static double hauteurLigne(Font police, FontRenderContext frc) {
        TextLayout tl = layout("Ag ع", police, frc);
        return tl.getAscent() + tl.getDescent() + tl.getLeading();
    }

    private static double hauteurLignes(List<TextLayout> lignes) {
        double total = 0;
        for (TextLayout tl : lignes) {
            total += tl.getAscent() + tl.getDescent() + tl.getLeading();
        }
        return total;
    }

    /** Dessine une ligne centrée dont le haut est à y. Retourne sa hauteur. */
    private static double dessinerCentre(Graphics2D g, String s, Font police, Color couleur, double cx, double y) {
        if (s == null || s.isBlank()) {
            return 0;
        }
        TextLayout tl = layout(s, police, g.getFontRenderContext());
        g.setColor(couleur);
        tl.draw(g, (float) xCentre(tl, cx), (float) (y + tl.getAscent()));
        return tl.getAscent() + tl.getDescent() + tl.getLeading();
    }

    /**
     * Position x pour centrer une ligne sur cx d'après ce qui est réellement dessiné.
     * En arabe (droite à gauche), le début de la ligne n'est pas à l'origine du TextLayout :
     * on centre donc sur ses limites visibles, pas sur son « advance ».
     */
    private static double xCentre(TextLayout tl, double cx) {
        java.awt.geom.Rectangle2D b = tl.getBounds();
        if (b.isEmpty()) {
            return cx - tl.getAdvance() / 2;
        }
        return cx - (b.getX() + b.getWidth() / 2);
    }

    private static double dessinerLignes(Graphics2D g, List<TextLayout> lignes, Color couleur, double cx, double y) {
        g.setColor(couleur);
        double yy = y;
        for (TextLayout tl : lignes) {
            tl.draw(g, (float) xCentre(tl, cx), (float) (yy + tl.getAscent()));
            yy += tl.getAscent() + tl.getDescent() + tl.getLeading();
        }
        return yy - y;
    }

    /** « texte arabe — traduction » : chaque partie commence sur sa propre ligne. */
    private static List<TextLayout> couperParagraphes(String s, Font police, FontRenderContext frc,
                                                      double largeur, int maxLignes) {
        List<TextLayout> resultat = new ArrayList<>();
        for (String partie : texte(s).split(" — |\n")) {
            if (!partie.isBlank() && resultat.size() < maxLignes && !partie.contains("\n")) {
                resultat.addAll(couper(partie.trim(), police, frc, largeur, maxLignes - resultat.size()));
            }
        }
        return resultat;
    }

    /** Découpe un texte en lignes (mot par mot) qui tiennent dans la largeur ; arabe compris. */
    private static List<TextLayout> couper(String s, Font police, FontRenderContext frc, double largeur, int maxLignes) {
        List<TextLayout> lignes = new ArrayList<>();
        if (s == null || s.isBlank()) {
            return lignes;
        }
        LineBreakMeasurer mesure = new LineBreakMeasurer(attribue(s, police).getIterator(), frc);
        int fin = s.length();
        while (mesure.getPosition() < fin && lignes.size() < maxLignes) {
            TextLayout tl = mesure.nextLayout((float) Math.max(60, largeur));
            if (tl == null) {
                break;
            }
            lignes.add(tl);
        }
        return lignes;
    }

    /**
     * Barre affichée pendant l'adhan : icône et nom de la prière, volume (− 80 % +)
     * et bouton Arrêter, séparés par de fins traits dorés.
     */
    private final class BarreAdhan extends JPanel {
        final javax.swing.JLabel titre = new javax.swing.JLabel();
        final javax.swing.JLabel valeur = new javax.swing.JLabel();
        Runnable arreter;
        java.util.function.IntConsumer volume;

        BarreAdhan() {
            super(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 10, 10));
            setOpaque(false);
            setVisible(false);
            setBorder(javax.swing.BorderFactory.createEmptyBorder(2, 18, 2, 18));
            titre.setFont(Theme.police(Font.BOLD, 18));
            titre.setForeground(Color.WHITE);
            titre.setIcon(new HautParleur());
            titre.setIconTextGap(10);
            valeur.setFont(Theme.police(Font.BOLD, 18));
            valeur.setForeground(Theme.GOLD);
            valeur.setPreferredSize(new java.awt.Dimension(64, 24));
            valeur.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
            javax.swing.JButton moins = bouton("−", "btnVolumeMoins", false);
            moins.addActionListener(e -> { if (volume != null) volume.accept(-10); });
            javax.swing.JButton plus = bouton("+", "btnVolumePlus", false);
            plus.addActionListener(e -> { if (volume != null) volume.accept(10); });
            javax.swing.JButton stop = bouton("■  " + I18n.t("adhan.arreter"), "btnArreterAdhan", true);
            stop.addActionListener(e -> { if (arreter != null) arreter.run(); });
            add(titre);
            add(new Trait());
            add(moins);
            add(valeur);
            add(plus);
            add(new Trait());
            add(stop);
        }

        /** Fin trait vertical doré entre les groupes. */
        private final class Trait extends javax.swing.JComponent {
            Trait() {
                setPreferredSize(new java.awt.Dimension(2, 30));
            }

            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(new Color(Theme.GOLD.getRed(), Theme.GOLD.getGreen(), Theme.GOLD.getBlue(), 110));
                g.fillRect(0, 0, 1, getHeight());
            }
        }

        /** Petite icône de haut-parleur dorée. */
        private final class HautParleur implements javax.swing.Icon {
            @Override
            public void paintIcon(java.awt.Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.GOLD);
                java.awt.geom.Path2D hp = new java.awt.geom.Path2D.Double();
                hp.moveTo(x + 2, y + 8);
                hp.lineTo(x + 7, y + 8);
                hp.lineTo(x + 13, y + 3);
                hp.lineTo(x + 13, y + 21);
                hp.lineTo(x + 7, y + 16);
                hp.lineTo(x + 2, y + 16);
                hp.closePath();
                g2.fill(hp);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new java.awt.geom.Arc2D.Double(x + 9, y + 6, 8, 12, -50, 100, java.awt.geom.Arc2D.OPEN));
                g2.draw(new java.awt.geom.Arc2D.Double(x + 9, y + 2, 14, 20, -50, 100, java.awt.geom.Arc2D.OPEN));
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return 24;
            }

            @Override
            public int getIconHeight() {
                return 24;
            }
        }

        void majVolume(int v) {
            valeur.setText(v + " %");
        }

        private javax.swing.JButton bouton(String texte, String nom, boolean principal) {
            javax.swing.JButton b = new javax.swing.JButton(texte) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(principal ? (getModel().isRollover() ? new Color(0xd9433a) : new Color(0xc0392b))
                            : (getModel().isRollover() ? new Color(255, 255, 255, 60) : new Color(255, 255, 255, 30)));
                    g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            b.setName(nom);
            b.setFocusable(false);
            b.setContentAreaFilled(false);
            b.setBorderPainted(false);
            b.setRolloverEnabled(true);
            b.setForeground(Color.WHITE);
            b.setFont(Theme.police(Font.BOLD, principal ? 16 : 18));
            b.setBorder(javax.swing.BorderFactory.createEmptyBorder(6, principal ? 18 : 14, 6, principal ? 18 : 14));
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            return b;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(11, 61, 46));   // fond plein : l'horloge derrière ne se voit pas à travers
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.setColor(Theme.GOLD);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, getHeight() - 2, getHeight() - 2);
            g2.dispose();
        }
    }
}
