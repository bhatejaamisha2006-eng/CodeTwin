package codetwin.lang;

import codetwin.exception.UnsupportedFileException;

import java.nio.file.Path;
import java.util.Locale;

/** Chooses the right tokenizer from a file's extension. */
public final class TokenizerFactory {

    private TokenizerFactory() {
    }

    public static Tokenizer forFile(Path file) throws UnsupportedFileException {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".java"))
            return new JavaTokenizer();
        if (name.endsWith(".c") || name.endsWith(".h"))
            return new CTokenizer();
        throw new UnsupportedFileException(file.getFileName().toString());
    }

    public static boolean isSupported(Path file) {
        try {
            forFile(file);
            return true;
        } catch (UnsupportedFileException e) {
            return false;
        }
    }
}
