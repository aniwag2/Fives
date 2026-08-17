import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;

/**
 * Draws a single playing card: face up, face down, or an empty slot.
 * Purely presentational - it holds no game state of its own.
 */
public class CardView extends JComponent {

    private static final long serialVersionUID = 1L;

    public static final int WIDTH = 74;
    public static final int HEIGHT = 104;

    private static final Color FACE = new Color(0xFFFFFF);
    private static final Color BACK = new Color(0x2B4C7E);
    private static final Color BACK_PATTERN = new Color(0x3E6BAF);
    private static final Color EMPTY = new Color(0x2F6B4F);
    private static final Color BORDER = new Color(0x1F2933);
    private static final Color RED_INK = new Color(0xC0392B);
    private static final Color BLACK_INK = new Color(0x1F2933);
    private static final Color SELECT = new Color(0xF1C40F);
    private static final Color CLEARED = new Color(0x27AE60);

    private Card card;
    private boolean faceUp;
    private boolean selected;
    private boolean cleared;
    private boolean dimmed;

    public CardView() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setMinimumSize(new Dimension(WIDTH, HEIGHT));
    }

    /** Shows a face-up card, or an empty slot when {@code card} is null. */
    public void showCard(Card card) {
        this.card = card;
        this.faceUp = true;
        repaint();
    }

    /** Shows a card back. */
    public void showBack() {
        this.card = null;
        this.faceUp = false;
        repaint();
    }

    /** Shows an empty slot. */
    public void showEmpty() {
        this.card = null;
        this.faceUp = true;
        repaint();
    }

    public Card getCard() {
        return this.card;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        repaint();
    }

    /** Outlines the card in green to mark it as swept off the field. */
    public void setCleared(boolean cleared) {
        this.cleared = cleared;
        repaint();
    }

    /** Fades the card to show it survived the guess. */
    public void setDimmed(boolean dimmed) {
        this.dimmed = dimmed;
        repaint();
    }

    public void resetMarks() {
        this.selected = false;
        this.cleared = false;
        this.dimmed = false;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth() - 1;
        int h = getHeight() - 1;
        int lift = this.selected ? 6 : 0;   // selected cards sit slightly proud
        RoundRectangle2D body = new RoundRectangle2D.Float(0, lift, w, h - lift, 12, 12);

        if (!this.faceUp) {
            paintBack(g2, body, w, h, lift);
        } else if (this.card == null) {
            paintEmpty(g2, body);
        } else {
            paintFace(g2, body, w, h, lift);
        }

        if (this.selected) {
            g2.setColor(SELECT);
            g2.setStroke(new BasicStroke(3f));
            g2.draw(body);
        } else if (this.cleared) {
            g2.setColor(CLEARED);
            g2.setStroke(new BasicStroke(3f));
            g2.draw(body);
        }
        g2.dispose();
    }

    private void paintEmpty(Graphics2D g2, RoundRectangle2D body) {
        g2.setColor(EMPTY);
        g2.fill(body);
        g2.setColor(new Color(0x25563F));
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[] {5f, 5f}, 0f));
        g2.draw(body);
    }

    private void paintBack(Graphics2D g2, RoundRectangle2D body, int w, int h, int lift) {
        g2.setColor(BACK);
        g2.fill(body);
        g2.setClip(body);
        g2.setColor(BACK_PATTERN);
        g2.setStroke(new BasicStroke(1.5f));
        for (int x = -h; x < w + h; x += 9) {
            g2.drawLine(x, lift, x + h, h);
            g2.drawLine(x, h, x + h, lift);
        }
        g2.setClip(null);
        g2.setColor(BORDER);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(body);
    }

    private void paintFace(Graphics2D g2, RoundRectangle2D body, int w, int h, int lift) {
        g2.setColor(FACE);
        g2.fill(body);
        g2.setColor(BORDER);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(body);

        Color ink = this.card.isRed() ? RED_INK : BLACK_INK;
        if (this.dimmed) {
            ink = blend(ink, FACE, 0.55f);
        }
        g2.setColor(ink);

        String rank = this.card.getRankName();
        String pip = this.card.getSuitGlyph();

        g2.setFont(new Font("SansSerif", Font.BOLD, 16));
        g2.drawString(rank, 6, lift + 20);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g2.drawString(pip, 6, lift + 34);

        // Centre pip, sized to fill the card face.
        g2.setFont(new Font("SansSerif", Font.PLAIN, 34));
        int pw = g2.getFontMetrics().stringWidth(pip);
        g2.drawString(pip, (w - pw) / 2, lift + (h - lift) / 2 + 16);

        // Bottom-right corner, rotated the way a real card is printed.
        g2.rotate(Math.PI, w / 2.0, (h + lift) / 2.0);
        g2.setFont(new Font("SansSerif", Font.BOLD, 16));
        g2.drawString(rank, 6, lift + 20);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g2.drawString(pip, 6, lift + 34);
    }

    private static Color blend(Color a, Color b, float t) {
        return new Color(
                Math.round(a.getRed() * (1 - t) + b.getRed() * t),
                Math.round(a.getGreen() * (1 - t) + b.getGreen() * t),
                Math.round(a.getBlue() * (1 - t) + b.getBlue() * t));
    }
}
