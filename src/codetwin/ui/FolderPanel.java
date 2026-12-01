package codetwin.ui;

import codetwin.engine.SimilarityEngine;
import codetwin.io.FileLoader;
import codetwin.io.FolderScan;
import codetwin.io.ReportWriter;
import codetwin.model.ComparisonResult;
import codetwin.model.Verdict;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/** "Check a folder" tab: compares every pair of submissions in a folder. */
@SuppressWarnings("serial")                 /* Swing windows are never saved to disk */
class FolderPanel extends JPanel {

    private final SimilarityEngine engine = new SimilarityEngine();
    private final ResultTableModel model = new ResultTableModel();
    private final JTable table = new JTable(model);
    private final HeatmapPanel heatmap = new HeatmapPanel(this::openPair);
    private final JLabel folderLabel = new JLabel("No folder chosen — or drag a folder onto this window");
    private final JLabel summary = new JLabel(" ");
    private final JSlider minimum = new JSlider(0, 100, 0);
    private final JLabel minimumLabel = new JLabel();
    private final JTextField search = new JTextField(14);
    private final JButton run = new JButton("Run check");
    private final JButton export = new JButton("Export CSV report…");
    private final JProgressBar progress = new JProgressBar(0, 100);
    private final JTextArea skipped = new JTextArea(4, 40);
    private List<ComparisonResult> allResults = List.of();
    private Path folder;
    private File lastFolder;

    FolderPanel(File startFolder) {
        super(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        lastFolder = startFolder;

        JButton choose = new JButton("Choose folder…");
        choose.addActionListener(event -> chooseFolder());
        run.addActionListener(event -> runCheck());
        export.addActionListener(event -> exportReport());
        run.setEnabled(false);
        export.setEnabled(false);
        progress.setStringPainted(true);

        minimum.setMajorTickSpacing(25);
        minimum.setPaintTicks(true);
        minimum.setToolTipText("Hide pairs below this similarity");
        minimum.addChangeListener(event -> refreshTable());
        search.setToolTipText("Show only pairs that include this name");
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { refreshTable(); }
            @Override public void removeUpdate(DocumentEvent event) { refreshTable(); }
            @Override public void changedUpdate(DocumentEvent event) { refreshTable(); }
        });

        JPanel folderRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        folderRow.add(choose);
        folderRow.add(run);
        folderRow.add(progress);
        folderRow.add(folderLabel);
        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        filterRow.add(new JLabel("Search name:"));
        filterRow.add(search);
        filterRow.add(new JLabel("   Minimum similarity:"));
        filterRow.add(minimum);
        filterRow.add(minimumLabel);
        filterRow.add(export);
        JPanel top = new JPanel(new BorderLayout());
        top.add(folderRow, BorderLayout.NORTH);
        top.add(filterRow, BorderLayout.CENTER);
        summary.setBorder(BorderFactory.createEmptyBorder(4, 8, 0, 0));
        top.add(summary, BorderLayout.SOUTH);

        table.setRowHeight(26);
        table.setAutoCreateRowSorter(true);
        table.setDefaultRenderer(Object.class, new VerdictRenderer());
        table.setDefaultRenderer(Double.class, new VerdictRenderer());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && table.getSelectedRow() >= 0)
                    openPair(model.resultAt(table.convertRowIndexToModel(table.getSelectedRow())));
            }
        });

        JTabbedPane views = new JTabbedPane();
        views.addTab("Table", new JScrollPane(table));
        views.addTab("Heatmap", new JScrollPane(heatmap));

        skipped.setEditable(false);
        JPanel skippedPanel = new JPanel(new BorderLayout());
        skippedPanel.add(new JLabel("Skipped files"), BorderLayout.NORTH);
        skippedPanel.add(new JScrollPane(skipped), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, views, skippedPanel);
        split.setResizeWeight(0.85);
        add(top, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);

        FileDropHandler dropFolder = new FileDropHandler(files -> {
            if (!files.isEmpty())
                check(files.get(0).isDirectory() ? files.get(0).toPath() : files.get(0).getParentFile().toPath());
        });
        setTransferHandler(dropFolder);
        table.setTransferHandler(dropFolder);
        heatmap.setTransferHandler(dropFolder);
        updateMinimumLabel();
    }

    private void chooseFolder() {
        JFileChooser chooser = new JFileChooser(lastFolder);
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION)
            return;
        check(chooser.getSelectedFile().toPath());
    }

    /** Checks a folder straight away, as if it had been chosen and "Run check" pressed. */
    void check(Path chosen) {
        folder = chosen;
        lastFolder = chosen.toFile();
        folderLabel.setText(chosen.toAbsolutePath().toString());
        runCheck();
    }

    /** Runs the comparison on a background thread so the window stays responsive. */
    private void runCheck() {
        run.setEnabled(false);
        export.setEnabled(false);
        progress.setValue(0);
        summary.setText("Checking…");

        new SwingWorker<CheckOutcome, Integer>() {
            @Override
            protected CheckOutcome doInBackground() throws Exception {
                FolderScan scan = FileLoader.loadFolder(folder);
                List<ComparisonResult> results = engine.compareAll(scan.files(), percent -> publish(percent));
                return new CheckOutcome(scan, results);
            }

            @Override
            protected void process(List<Integer> percents) {
                progress.setValue(percents.get(percents.size() - 1));
            }

            @Override
            protected void done() {
                run.setEnabled(true);
                try {
                    show(get());
                } catch (ExecutionException e) {
                    summary.setText("Check failed");
                    JOptionPane.showMessageDialog(FolderPanel.this, "Could not check the folder: "
                            + e.getCause().getMessage(), "CodeTwin", JOptionPane.ERROR_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void show(CheckOutcome outcome) {
        allResults = outcome.results();
        progress.setValue(100);
        skipped.setText(outcome.scan().skipped().isEmpty() ? "None" : String.join("\n", outcome.scan().skipped()));
        heatmap.setData(outcome.scan().files(), allResults);
        summary.setText(String.format("<html>%d files, %d pairs compared &nbsp;&nbsp; %s &nbsp; %s &nbsp; %s"
                        + " &nbsp;&nbsp; <i>Double-click a row, or click a heatmap cell, to see the matching code.</i></html>",
                outcome.scan().files().size(), allResults.size(),
                chip(Verdict.LIKELY_COPIED), chip(Verdict.SUSPICIOUS), chip(Verdict.LOOKS_ORIGINAL)));
        export.setEnabled(!allResults.isEmpty());
        refreshTable();
    }

    /** A coloured "● 3 Likely copied" count for the summary line. */
    private String chip(Verdict verdict) {
        long count = allResults.stream().filter(r -> r.verdict() == verdict).count();
        String hex = String.format("#%06x", Theme.colorFor(verdict).getRGB() & 0xffffff);
        return String.format("<font color='%s'><b>● %d %s</b></font>", hex, count, verdict.label());
    }

    /** Applies the search box and the minimum-similarity slider to the table. */
    private void refreshTable() {
        String text = search.getText().trim().toLowerCase(Locale.ROOT);
        List<ComparisonResult> shown = new ArrayList<>();
        for (ComparisonResult r : allResults)
            if (r.similarity() >= minimum.getValue()
                    && (text.isEmpty() || r.first().name().toLowerCase(Locale.ROOT).contains(text)
                        || r.second().name().toLowerCase(Locale.ROOT).contains(text)))
                shown.add(r);
        model.setResults(shown);
        updateMinimumLabel();
    }

    private void updateMinimumLabel() {
        minimumLabel.setText(String.format("%3d%%   (%d of %d pairs shown)", minimum.getValue(),
                model.getRowCount(), allResults.size()));
    }

    private void openPair(ComparisonResult result) {
        SideBySidePanel view = new SideBySidePanel();
        view.show(result);
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                String.format("%s vs %s — %.1f%% similar (%s)", result.first().name(), result.second().name(),
                        result.similarity(), result.verdict().label()));
        dialog.add(view);
        dialog.setSize(1150, 720);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void exportReport() {
        JFileChooser chooser = new JFileChooser(lastFolder);
        chooser.setSelectedFile(new File(lastFolder, "codetwin_report.csv"));
        chooser.setFileFilter(new FileNameExtensionFilter("CSV file", "csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION)
            return;
        Path output = chooser.getSelectedFile().toPath();
        try {
            ReportWriter.writeCsv(output, allResults);
            JOptionPane.showMessageDialog(this, "Report saved to\n" + output, "CodeTwin", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Could not save the report: " + e.getMessage(), "CodeTwin",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private record CheckOutcome(FolderScan scan, List<ComparisonResult> results) {
    }

    /** Table rows, one per compared pair. */
    private static class ResultTableModel extends AbstractTableModel {

        private static final String[] COLUMNS =
                { "File A", "File B", "Similarity %", "Lines matched in A %", "Lines matched in B %", "Verdict" };
        private List<ComparisonResult> results = List.of();

        void setResults(List<ComparisonResult> results) {
            this.results = results;
            fireTableDataChanged();
        }

        ComparisonResult resultAt(int row) {
            return results.get(row);
        }

        @Override
        public int getRowCount() {
            return results.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Class<?> getColumnClass(int column) {
            return column >= 2 && column <= 4 ? Double.class : String.class;
        }

        @Override
        public Object getValueAt(int row, int column) {
            ComparisonResult r = results.get(row);
            return switch (column) {
                case 0 -> r.first().name();
                case 1 -> r.second().name();
                case 2 -> r.similarity();
                case 3 -> r.percentLinesMatchedFirst();
                case 4 -> r.percentLinesMatchedSecond();
                default -> r.verdict().label();
            };
        }
    }

    /** Formats percentages, colours each row by its verdict and adds a hover tip. */
    private class VerdictRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            Object text = value instanceof Double d ? String.format("%.1f", d) : value;
            super.getTableCellRendererComponent(table, text, selected, focused, row, column);
            ComparisonResult result = model.resultAt(table.convertRowIndexToModel(row));
            if (!selected)
                setForeground(Theme.colorFor(result.verdict()));
            setHorizontalAlignment(value instanceof Double ? RIGHT : LEFT);
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 12));
            setToolTipText(String.format("%s vs %s: %.1f%% similar. Double-click to see the matching code.",
                    result.first().name(), result.second().name(), result.similarity()));
            return this;
        }
    }
}
