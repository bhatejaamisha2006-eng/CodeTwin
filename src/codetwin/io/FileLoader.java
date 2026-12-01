package codetwin.io;

import codetwin.engine.Fingerprinter;
import codetwin.exception.CodeTwinException;
import codetwin.exception.EmptySourceException;
import codetwin.lang.Tokenizer;
import codetwin.lang.TokenizerFactory;
import codetwin.model.SourceFile;
import codetwin.model.Token;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Reads source files from disk and prepares them for comparison. */
public final class FileLoader {

    private FileLoader() {
    }

    /** Loads one file. Throws if it does not exist, is not supported or has too little code. */
    public static SourceFile load(Path path) throws IOException, CodeTwinException {
        if (!Files.isRegularFile(path))
            throw new NoSuchFileException(path.toString());

        TokenizerFactory.forFile(path);                     /* reject unsupported files before reading them */
        return fromText(path, readText(path));
    }

    /**
     * Prepares source code that is already in memory, for example a file uploaded through the
     * website. The path is only used for the file name and its extension.
     */
    public static SourceFile fromText(Path path, String content) throws CodeTwinException {
        Tokenizer tokenizer = TokenizerFactory.forFile(path);
        List<Token> tokens = tokenizer.tokenize(content);
        if (tokens.size() < Fingerprinter.MIN_TOKENS)
            throw new EmptySourceException(path.getFileName().toString(), tokens.size(), Fingerprinter.MIN_TOKENS);

        return new SourceFile(path, tokenizer.languageName(), List.of(content.split("\r?\n", -1)),
                tokens, Fingerprinter.fingerprints(tokens));
    }

    /**
     * Loads every supported file in a folder and its sub-folders. Files that cannot be used
     * are not fatal: they are listed in the result with the reason, and the rest are loaded.
     */
    public static FolderScan loadFolder(Path folder) throws IOException {
        if (!Files.isDirectory(folder))
            throw new NoSuchFileException(folder.toString());

        List<Path> paths;
        try (Stream<Path> walk = Files.walk(folder)) {
            paths = walk.filter(Files::isRegularFile).sorted().toList();
        }

        List<SourceFile> loaded = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (Path path : paths) {
            if (!TokenizerFactory.isSupported(path))
                continue;                                    /* ignore unrelated files such as .txt or .class */
            try {
                loaded.add(load(path));
            } catch (CodeTwinException | IOException e) {
                skipped.add(folder.relativize(path) + ": " + e.getMessage());
            }
        }
        return new FolderScan(loaded, skipped);
    }

    /** Reads UTF-8 text; falls back to Latin-1 for files saved by older editors. */
    private static String readText(Path path) throws IOException {
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (CharacterCodingException e) {
            return Files.readString(path, StandardCharsets.ISO_8859_1);
        }
    }
}
