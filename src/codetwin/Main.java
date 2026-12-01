package codetwin;

import codetwin.engine.SimilarityEngine;
import codetwin.exception.CodeTwinException;
import codetwin.io.FileLoader;
import codetwin.io.FolderScan;
import codetwin.model.ComparisonResult;
import codetwin.ui.MainWindow;

import javax.swing.SwingUtilities;
import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;

/**
 * Starts CodeTwin.
 *
 *   java -cp out codetwin.Main                     opens the window
 *   java -cp out codetwin.Main A.java B.java       compares two files in the terminal
 *   java -cp out codetwin.Main --folder dir        checks every pair of files in a folder
 */
public class Main {

    public static void main(String[] args) {
        try {
            if (args.length == 0) {
                SwingUtilities.invokeLater(() -> new MainWindow().setVisible(true));
            } else if (args.length == 2 && args[0].equals("--folder")) {
                checkFolder(Path.of(args[1]));
            } else if (args.length == 2) {
                compareTwo(Path.of(args[0]), Path.of(args[1]));
            } else {
                System.out.println("Usage: codetwin.Main [fileA fileB | --folder folder]");
                System.exit(2);
            }
        } catch (NoSuchFileException e) {
            System.out.println("Error: file or folder not found: " + e.getMessage());
            System.exit(1);
        } catch (CodeTwinException | IOException e) {
            System.out.println("Error: " + e.getMessage());
            System.exit(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void compareTwo(Path a, Path b) throws IOException, CodeTwinException {
        ComparisonResult r = new SimilarityEngine().compare(FileLoader.load(a), FileLoader.load(b));
        System.out.printf("%s vs %s%n", r.first().name(), r.second().name());
        System.out.printf("Similarity: %.1f%% (%s)%n", r.similarity(), r.verdict().label());
        System.out.printf("Lines matched: %.1f%% of %s, %.1f%% of %s%n",
                r.percentLinesMatchedFirst(), r.first().name(), r.percentLinesMatchedSecond(), r.second().name());
    }

    private static void checkFolder(Path folder) throws IOException, InterruptedException {
        FolderScan scan = FileLoader.loadFolder(folder);
        List<ComparisonResult> results = new SimilarityEngine().compareAll(scan.files(), percent -> { });
        System.out.printf("%d files loaded, %d pairs compared%n", scan.files().size(), results.size());
        for (ComparisonResult r : results)
            System.out.printf("%6.1f%%  %-16s %-26s %s%n", r.similarity(), r.verdict().label(),
                    r.first().name(), r.second().name());
        for (String message : scan.skipped())
            System.out.println("Skipped " + message);
    }
}
