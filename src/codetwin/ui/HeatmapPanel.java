package codetwin.ui;

import codetwin.model.ComparisonResult;
import codetwin.model.SourceFile;
import codetwin.model.Verdict;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A grid with every student on both axes. Each cell is coloured by how similar the two files are,
 * so groups of students who share code stand out at a glance. Hover for the score, click to open.
 */
@SuppressWarnings("serial")                 /* Swing windows are never saved to disk */
class HeatmapPanel extends JComponent {

    private static final int CELL = 46;
    private static final int LABEL_WIDTH = 170;
    private static final int HEADER = 30;

    private final Consumer<ComparisonResult> onOpen;
    private final List<String> names = new ArrayList<>();
    private final Map<String, ComparisonResult> pairs = new HashMap<>();
    private int hoverRow = -1, hoverColumn = -1;

    HeatmapPanel(Consumer<ComparisonResult> onOpen) {
        this.onOpen = onOpen;
        setToolTipText("");
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                hover(event);
            }

            @Override
            public void mouseExited(MouseEvent event) {
                hoverRow = hoverColumn = -1;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent event) {
                ComparisonResult result = resultAt(event);
                if (result != null)
                    onOpen.accept(result);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    void setData(List<SourceFile> files, List<ComparisonResult> results) {
        names.clear();
        pairs.clear();
        files.stream().map(SourceFile::name).sorted().forEach(names::add);
        for (ComparisonResult r : results) {
            pairs.put(key(r.first().name(), r.second().name()), r);
            pairs.put(key(r.second().name(), r.first().name()), r);
        }
        setPreferredSize(new Dimension(LABEL_WIDTH + names.size() * CELL + 20, HEADER + names.size() * CELL + 20));
        revalidate();
        repaint();
    }

    @Override
    public String getToolTipText(MouseEvent event) {
        ComparisonResult r = resultAt(event);
        if (r == null)
            return null;
        return String.format("<html><b>%s</b> vs <b>%s</b><br>%.1f%% similar — %s<br><i>Click to see the code</i></html>",
                r.first().name(), r.second().name(), r.similarity(), r.verdict().label());
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, getWidth(), getHeight());
        if (names.isEmpty()) {
            g.setColor(Color.GRAY);
            g.drawString("Run a check to see the class heatmap.", 20, 30);
            g.dispose();
            return;
        }

        Font plain = new Font(Font.SANS_SERIF, Font.PLAIN, 12), bold = plain.deriveFont(Font.BOLD);
        for (int i = 0; i < names.size(); i++) {
            g.setFont(i == hoverRow ? bold : plain);
            g.setColor(Color.DARK_GRAY);
            g.drawString((i + 1) + ". " + names.get(i), 8, HEADER + i * CELL + CELL / 2 + 5);
            g.setFont(i == hoverColumn ? bold : plain);
            g.drawString(String.valueOf(i + 1), LABEL_WIDTH + i * CELL + CELL / 2 - 4, HEADER - 10);
        }

        g.setFont(bold);
        FontMetrics metrics = g.getFontMetrics();
        for (int row = 0; row < names.size(); row++)
            for (int column = 0; column < names.size(); column++) {
                int x = LABEL_WIDTH + column * CELL, y = HEADER + row * CELL;
                ComparisonResult r = row == column ? null : pairs.get(key(names.get(row), names.get(column)));
                g.setColor(row == column ? new Color(236, 238, 241) : cellColor(r));
                g.fillRoundRect(x + 2, y + 2, CELL - 4, CELL - 4, 8, 8);
                if (r != null) {
                    String text = String.format("%.0f", r.similarity());
                    g.setColor(r.similarity() >= 50 ? Color.WHITE : Color.DARK_GRAY);
                    g.drawString(text, x + (CELL - metrics.stringWidth(text)) / 2, y + CELL / 2 + 5);
                }
                if (row == hoverRow && column == hoverColumn && r != null) {
                    g.setColor(Color.BLACK);
                    g.setStroke(new BasicStroke(2));
                    g.drawRoundRect(x + 2, y + 2, CELL - 4, CELL - 4, 8, 8);
                }
            }
        g.dispose();
    }

    /** Pale for low scores, deeper verdict colour for high ones. */
    private static Color cellColor(ComparisonResult r) {
        if (r == null)
            return new Color(245, 245, 245);
        Color strong = Theme.colorFor(r.verdict());
        double strength = r.verdict() == Verdict.LOOKS_ORIGINAL ? 0.15 + 0.5 * r.similarity() / 50 : 0.55 + 0.45 * r.similarity() / 100;
        return blend(Color.WHITE, strong, Math.min(strength, 1));
    }

    private static Color blend(Color from, Color to, double amount) {
        return new Color(
                (int) (from.getRed() + (to.getRed() - from.getRed()) * amount),
                (int) (from.getGreen() + (to.getGreen() - from.getGreen()) * amount),
                (int) (from.getBlue() + (to.getBlue() - from.getBlue()) * amount));
    }

    private void hover(MouseEvent event) {
        int row = (event.getY() - HEADER) / CELL, column = (event.getX() - LABEL_WIDTH) / CELL;
        boolean inside = event.getY() >= HEADER && event.getX() >= LABEL_WIDTH && row < names.size() && column < names.size();
        hoverRow = inside ? row : -1;
        hoverColumn = inside ? column : -1;
        setCursor(resultAt(event) != null ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
        repaint();
    }

    private ComparisonResult resultAt(MouseEvent event) {
        if (event.getY() < HEADER || event.getX() < LABEL_WIDTH)
            return null;
        int row = (event.getY() - HEADER) / CELL, column = (event.getX() - LABEL_WIDTH) / CELL;
        if (row >= names.size() || column >= names.size() || row == column)
            return null;
        return pairs.get(key(names.get(row), names.get(column)));
    }

    private static String key(String a, String b) {
        return a + "\u0000" + b;
    }
}
