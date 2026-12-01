package codetwin.ui;

import codetwin.engine.SimilarityEngine;
import codetwin.exception.CodeTwinException;
import codetwin.io.FileLoader;
import codetwin.model.ComparisonResult;
import codetwin.model.Verdict;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;

/** "Compare two files" tab. */
@SuppressWarnings("serial")                 /* Swing windows are never saved to disk */
class ComparePanel extends JPanel {

    private final SimilarityEngine engine = new SimilarityEngine();
    private final Path[] chosen = new Path[2];
    private final JLabel[] chosenLabels = { new JLabel("No file chosen"), new JLabel("No file chosen") };
    private final GaugePanel gauge = new GaugePanel();
    private final JLabel score = new JLabel("Choose or drop two files");
    private final JLabel details = new JLabel("Tip: drag files from Finder straight onto the two code panes below.");
    private final SideBySidePanel sideBySide = new SideBySidePanel();
    private File lastFolder;

    ComparePanel(File startFolder) {
        super(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        lastFolder = startFolder;

        JPanel pickers = new JPanel();
        pickers.setLayout(new BoxLayout(pickers, BoxLayout.Y_AXIS));
        pickers.add(pickerRow("File A:", 0));
        pickers.add(pickerRow("File B:", 1));

        JButton compare = new JButton("Compare");
        compare.addActionListener(event -> compare());
        compare.setToolTipText("Compare the two files (Ctrl/⌘ + Enter)");
        JButton swap = new JButton("⇄ Swap");
        swap.setToolTipText("Swap File A and File B");
        swap.addActionListener(event -> swap());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        buttons.add(compare);
        buttons.add(swap);
        pickers.add(buttons);

        score.setFont(Theme.SCORE_FONT);
        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(score);
        text.add(details);
        JPanel result = new JPanel(new BorderLayout(12, 0));
        result.add(gauge, BorderLayout.WEST);
        result.add(text, BorderLayout.CENTER);

        JPanel header = new JPanel(new BorderLayout(20, 0));
        header.add(pickers, BorderLayout.CENTER);
        header.add(result, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);
        add(sideBySide, BorderLayout.CENTER);

        sideBySide.setDropHandlers(new FileDropHandler(files -> dropped(files, 0)),
                new FileDropHandler(files -> dropped(files, 1)));
        int shortcutKey = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke('\n', shortcutKey), "compare");
        getActionMap().put("compare", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                compare();
            }
        });
    }

    private JPanel pickerRow(String caption, int index) {
        JButton browse = new JButton("Browse…");
        browse.addActionListener(event -> choose(index));
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        row.add(new JLabel(caption));
        row.add(browse);
        row.add(chosenLabels[index]);
        return row;
    }

    private void choose(int index) {
        JFileChooser chooser = new JFileChooser(lastFolder);
        chooser.setFileFilter(new FileNameExtensionFilter("Java or C source (.java, .c, .h)", "java", "c", "h"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION)
            return;
        File file = chooser.getSelectedFile();
        lastFolder = file.getParentFile();
        setFile(index, file.toPath());
        compareIfReady();
    }

    /** Dropping two files anywhere fills both sides; dropping one fills the side it was dropped on. */
    private void dropped(List<File> files, int side) {
        if (files.isEmpty())
            return;
        if (files.size() >= 2) {
            setFile(0, files.get(0).toPath());
            setFile(1, files.get(1).toPath());
        } else {
            setFile(side, files.get(0).toPath());
        }
        lastFolder = files.get(0).getParentFile();
        compareIfReady();
    }

    private void swap() {
        if (chosen[0] == null && chosen[1] == null)
            return;
        Path first = chosen[0], second = chosen[1];
        setFile(0, second);
        setFile(1, first);
        compareIfReady();
    }

    private void setFile(int index, Path file) {
        chosen[index] = file;
        chosenLabels[index].setText(file == null ? "No file chosen" : file.getFileName().toString());
        chosenLabels[index].setToolTipText(file == null ? null : file.toAbsolutePath().toString());
    }

    /** Compares two files directly, as if they had been chosen with the Browse buttons. */
    void compare(Path first, Path second) {
        setFile(0, first);
        setFile(1, second);
        compare();
    }

    private void compareIfReady() {
        if (chosen[0] != null && chosen[1] != null)
            compare();
        else
            details.setText("Now choose or drop File " + (chosen[0] == null ? "A" : "B") + ".");
    }

    private void compare() {
        if (chosen[0] == null || chosen[1] == null) {
            JOptionPane.showMessageDialog(this, "Please choose both files first.", "CodeTwin",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            ComparisonResult result = engine.compare(FileLoader.load(chosen[0]), FileLoader.load(chosen[1]));
            score.setText(result.verdict().label());
            score.setForeground(Theme.colorFor(result.verdict()));
            details.setText(String.format("%.1f%% of the smaller file's code structure also appears in the other file.",
                    result.similarity()));
            gauge.animateTo(result.similarity());
            sideBySide.show(result);
        } catch (CodeTwinException e) {
            showError(e.getMessage());
        } catch (NoSuchFileException e) {
            showError("File not found: " + e.getMessage());
        } catch (IOException e) {
            showError("Could not read file: " + e.getMessage());
        }
    }

    private void showError(String message) {
        score.setText("Could not compare");
        score.setForeground(Theme.colorFor(Verdict.LIKELY_COPIED));
        details.setText(message);
        gauge.reset();
        sideBySide.clear();
        JOptionPane.showMessageDialog(this, message, "CodeTwin", JOptionPane.ERROR_MESSAGE);
    }
}
