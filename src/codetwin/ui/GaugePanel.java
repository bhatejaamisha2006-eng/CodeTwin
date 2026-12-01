package codetwin.ui;

import codetwin.model.Verdict;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;

/** A round dial that sweeps up to the similarity score, coloured by verdict. */
@SuppressWarnings("serial")                 /* Swing windows are never saved to disk */
class GaugePanel extends JComponent {

    private static final int SWEEP_DEGREES = 270;
    private static final Color TRACK = new Color(226, 230, 235);

    private final Timer animation = new Timer(15, event -> step());
    private double shown;                    /* value currently drawn */
    private double target;                   /* value the animation is moving towards */

    GaugePanel() {
        setPreferredSize(new Dimension(130, 130));
    }

    /** Animates the dial from its current value to the new score over about half a second. */
    void animateTo(double score) {
        target = score;
        animation.restart();
    }

    void reset() {
        animation.stop();
        shown = target = 0;
        repaint();
    }

    private void step() {
        double distance = target - shown;
        if (Math.abs(distance) < 0.5) {
            shown = target;
            animation.stop();
        } else {
            shown += distance * 0.12;        /* ease out: fast at first, slower near the end */
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int size = Math.min(getWidth(), getHeight()) - 16;
        int x = (getWidth() - size) / 2, y = (getHeight() - size) / 2;

        g.setStroke(new BasicStroke(12, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(TRACK);
        g.draw(new Arc2D.Double(x, y, size, size, 225, -SWEEP_DEGREES, Arc2D.OPEN));
        if (shown > 0) {
            g.setColor(Theme.colorFor(Verdict.forScore(shown)));
            g.draw(new Arc2D.Double(x, y, size, size, 225, -SWEEP_DEGREES * shown / 100, Arc2D.OPEN));
        }

        String text = String.format("%.0f%%", shown);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, size / 4));
        FontMetrics metrics = g.getFontMetrics();
        g.setColor(shown > 0 ? Theme.colorFor(Verdict.forScore(shown)) : Color.GRAY);
        g.drawString(text, (getWidth() - metrics.stringWidth(text)) / 2, getHeight() / 2 + metrics.getAscent() / 3);
        g.dispose();
    }
}
