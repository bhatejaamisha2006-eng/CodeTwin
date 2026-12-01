package codetwin.io;

import codetwin.model.SourceFile;

import java.util.List;

/**
 * The files loaded from a folder, plus a message for each file that had to be skipped.
 *
 * @param files   files ready to compare
 * @param skipped one "file: reason" message per skipped file
 */
public record FolderScan(List<SourceFile> files, List<String> skipped) {
}
