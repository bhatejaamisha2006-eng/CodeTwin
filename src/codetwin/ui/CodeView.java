package codetwin.ui;

import codetwin.model.SourceFile;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Timer;
import javax.swing.TransferHandler;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultHighlighter;
import javax.swing.text.Highlighter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;

/**
 * Shows one file with line numbers, highlighting the lines that also appear in the other file.
 * Clicking a highlighted line reports it to a listener, so the other side can jump to its match.
 */
@SuppressWarnings("serial")                 /* Swing windows are never saved to disk */
class CodeView extends JPanel {

    private static final Color FLASH = new Color(255, 160, 160);
    private static final String DROP_HINT = "\n\n\n        Drag a .java or .c file here\n        or use the Browse… button above";

    private final JLabel title = new JLabel(" ");
    private final JTextArea code = new JTextArea();
    private final Highlighter.HighlightPainter matchPainter =
            new DefaultHighlighter.DefaultHighlightPainter(Theme.MATCH_HIGHLIGHT);
    private final Highlighter.HighlightPainter flashPainter = new DefaultHighlighter.DefaultHighlightPainter(FLASH);
    private Set<Integer> matchedLines = Set.of();
    private IntConsumer onMatchedLineClicked = line -> { };
    private Object flashTag;
    private Timer flashTimer;

    CodeView() {
        super(new BorderLayout());
        title.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        title.setOpaque(true);
        title.setBackground(Theme.HEADER_BACKGROUND);
        code.setEditable(false);
        code.setFont(Theme.CODE_FONT);
        add(title, BorderLayout.NORTH);
        add(new JScrollPane(code), BorderLayout.CENTER);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                boolean overMatch = matchedLines.contains(lineAt(event));
                code.setCursor(overMatch ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
                code.setToolTipText(overMatch ? "Click to jump to the matching code in the other file" : null);
            }

            @Override
            public void mouseClicked(MouseEvent event) {
                int line = lineAt(event);
                if (matchedLines.contains(line)) {
                    flash(line);
                    onMatchedLineClicked.accept(line);
                }
            }
        };
        code.addMouseListener(mouse);
        code.addMouseMotionListener(mouse);
    }

    void onMatchedLineClicked(IntConsumer listener) {
        onMatchedLineClicked = listener;
    }

    /** Lets files be dropped on this view (on both the header and the text). */
    void setDropHandler(TransferHandler handler) {
        setTransferHandler(handler);
        code.setTransferHandler(handler);
    }

    void show(SourceFile file, Set<Integer> matched, double percentMatched) {
        title.setText(String.format("%s   —   %.0f%% of its code lines match   (click a red line to jump)",
                file.name(), percentMatched));
        matchedLines = matched;

        List<String> lines = file.lines();
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < lines.size(); i++)
            text.append(String.format("%4d  %s%n", i + 1, lines.get(i).replace("\t", "    ")));
        code.setText(text.toString());

        code.getHighlighter().removeAllHighlights();
        flashTag = null;
        for (int line : matched)
            highlight(line, matchPainter);
        code.setCaretPosition(0);
    }

    void clear(String message) {
        title.setText(message);
        matchedLines = Set.of();
        code.getHighlighter().removeAllHighlights();
        code.setText(DROP_HINT);
    }

    /** Scrolls so that the line is in view, with a few lines of context above it, and flashes it. */
    void scrollToLine(int line) {
        try {
            Rectangle2D top = code.modelToView2D(code.getLineStartOffset(Math.max(line - 4, 0)));
            if (top != null)
                code.scrollRectToVisible(new Rectangle(0, (int) top.getY(), 1, code.getVisibleRect().height));
        } catch (BadLocationException e) {
            return;
        }
        flash(line);
    }

    /** Briefly shows the line in a stronger colour, then returns it to the normal highlight. */
    private void flash(int line) {
        if (flashTimer != null)
            flashTimer.stop();
        if (flashTag != null)
            code.getHighlighter().removeHighlight(flashTag);
        flashTag = highlight(line, flashPainter);
        flashTimer = new Timer(1200, event -> {
            if (flashTag != null)
                code.getHighlighter().removeHighlight(flashTag);
            flashTag = null;
        });
        flashTimer.setRepeats(false);
        flashTimer.start();
    }

    private Object highlight(int line, Highlighter.HighlightPainter painter) {
        try {
            return code.getHighlighter().addHighlight(code.getLineStartOffset(line - 1),
                    code.getLineEndOffset(line - 1), painter);
        } catch (BadLocationException e) {
            throw new IllegalStateException("Line outside the file", e);
        }
    }

    private int lineAt(MouseEvent event) {
        try {
            return code.getLineOfOffset(code.viewToModel2D(event.getPoint())) + 1;
        } catch (BadLocationException e) {
            return -1;
        }
    }
}
