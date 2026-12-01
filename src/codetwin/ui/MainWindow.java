package codetwin.ui;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import java.io.File;

/** The application window with its two tabs. */
@SuppressWarnings("serial")                 /* Swing windows are never saved to disk */
public final class MainWindow extends JFrame {

    public MainWindow() {
        super("CodeTwin — Source Code Plagiarism Checker");
        File samples = new File("samples");
        File startFolder = samples.isDirectory() ? samples : new File(System.getProperty("user.home"));

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Compare two files", new ComparePanel(startFolder));
        tabs.addTab("Check a folder", new FolderPanel(startFolder));
        add(tabs);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1200, 780);
        setLocationRelativeTo(null);
    }
}
