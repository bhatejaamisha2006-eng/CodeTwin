package codetwin.io;

import codetwin.model.ComparisonResult;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** Saves batch results as a CSV file that opens in Excel or Google Sheets. */
public final class ReportWriter {

    private ReportWriter() {
    }

    public static void writeCsv(Path output, List<ComparisonResult> results) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(output, StandardCharsets.UTF_8)) {
            writer.write("File A,File B,Similarity %,Lines matched in A %,Lines matched in B %,Verdict");
            writer.newLine();
            for (ComparisonResult r : results) {
                writer.write(String.join(",",
                        quote(r.first().name()),
                        quote(r.second().name()),
                        format(r.similarity()),
                        format(r.percentLinesMatchedFirst()),
                        format(r.percentLinesMatchedSecond()),
                        quote(r.verdict().label())));
                writer.newLine();
            }
        }
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    /** Wraps a value in quotes and doubles any quote inside it, as CSV requires. */
    private static String quote(String value) {
        return '"' + value.replace("\"", "\"\"") + '"';
    }
}
