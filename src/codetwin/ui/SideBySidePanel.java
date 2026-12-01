package codetwin.ui;

import codetwin.model.ComparisonResult;

import javax.swing.JPanel;
import javax.swing.TransferHandler;
import java.awt.GridLayout;
import java.util.Map;

/**
 * Two code views next to each other: the first file on the left, the second on the right.
 * Clicking a highlighted line on one side scrolls the other side to the matching line.
 */
@SuppressWarnings("serial")                 /* Swing windows are never saved to disk */
class SideBySidePanel extends JPanel {

    private final CodeView left = new CodeView();
    private final CodeView right = new CodeView();
    private Map<Integer, Integer> leftToRight = Map.of();
    private Map<Integer, Integer> rightToLeft = Map.of();

    SideBySidePanel() {
        super(new GridLayout(1, 2, 8, 0));
        add(left);
        add(right);
        left.onMatchedLineClicked(line -> jump(right, leftToRight, line));
        right.onMatchedLineClicked(line -> jump(left, rightToLeft, line));
        clear();
    }

    void show(ComparisonResult result) {
        leftToRight = result.linksFirstToSecond();
        rightToLeft = result.linksSecondToFirst();
        left.show(result.first(), result.matchedLinesFirst(), result.percentLinesMatchedFirst());
        right.show(result.second(), result.matchedLinesSecond(), result.percentLinesMatchedSecond());
    }

    void clear() {
        leftToRight = rightToLeft = Map.of();
        left.clear("File A");
        right.clear("File B");
    }

    void setDropHandlers(TransferHandler forLeft, TransferHandler forRight) {
        left.setDropHandler(forLeft);
        right.setDropHandler(forRight);
    }

    private static void jump(CodeView target, Map<Integer, Integer> links, int line) {
        Integer match = links.get(line);
        if (match != null)
            target.scrollToLine(match);
    }
}
