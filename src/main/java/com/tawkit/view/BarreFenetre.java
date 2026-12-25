package com.tawkit.view;

import com.tawkit.util.I18n;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JButton;
import javax.swing.Timer;

/**
 * Bouton ✕ qui apparaît dans le coin du haut quand la souris touche le haut de l'écran
 * (à droite, ou à gauche en arabe) : un clic ferme l'application.
 */
public class BarreFenetre extends JButton {

    private static final Color FOND = new Color(27, 30, 33, 235);
    private static final Color ROUGE = new Color(0xc42b1c);

    /** Action de fermeture, fournie par Navigation. */
    public interface Actions {
        void quitter();
    }

    private final Timer masquage;

    /** Crée le bouton ✕, caché au départ ; un clic appelle actions.quitter(). */
    public BarreFenetre(Actions actions) {
        setName("btnQuitterApplication");
        setToolTipText(I18n.t("barre.quitter"));
        setFocusable(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(58, 44));
        setVisible(false);
        masquage = new Timer(1200, e -> cacher());     // après 1,2 s : on cache le ✕
        masquage.setRepeats(false);                    // une seule fois (pas toutes les 1,2 s)
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { masquage.stop(); }      // souris dessus : il reste
            @Override public void mouseExited(MouseEvent e) { masquage.restart(); }    // souris partie : 1,2 s puis caché
        });
        addActionListener(e -> actions.quitter());     // clic → Navigation.quitterApplication()
    }

    /** Montre le ✕ ; il se cache tout seul après 1,2 s si la souris ne vient pas dessus. */
    public void montrer() {
        setVisible(true);
        masquage.restart();   // disparaît si la souris ne vient pas dessus
    }

    /** Cache le ✕. */
    public void cacher() {
        setVisible(false);
    }

    /** Dessine le bouton : fond arrondi (rouge au survol) et la croix. */
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(getModel().isRollover() ? ROUGE : FOND);
        g2.fillRoundRect(0, -14, getWidth(), getHeight() + 14, 14, 14);
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.CAP_ROUND));
        int cx = getWidth() / 2;
        int cy = getHeight() / 2;
        g2.drawLine(cx - 7, cy - 7, cx + 7, cy + 7);
        g2.drawLine(cx + 7, cy - 7, cx - 7, cy + 7);
        g2.dispose();
    }
}
