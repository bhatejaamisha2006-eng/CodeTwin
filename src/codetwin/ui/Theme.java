package codetwin.ui;

import codetwin.model.Verdict;

import java.awt.Color;
import java.awt.Font;

/** Colours and fonts shared by all screens. */
final class Theme {

    static final Color MATCH_HIGHLIGHT = new Color(255, 214, 214);
    static final Color HEADER_BACKGROUND = new Color(240, 243, 247);
    static final Font CODE_FONT = new Font(Font.MONOSPACED, Font.PLAIN, 13);
    static final Font SCORE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 26);

    private Theme() {
    }

    static Color colorFor(Verdict verdict) {
        return switch (verdict) {
            case LIKELY_COPIED -> new Color(198, 40, 40);
            case SUSPICIOUS -> new Color(230, 81, 0);
            case LOOKS_ORIGINAL -> new Color(46, 125, 50);
        };
    }
}
