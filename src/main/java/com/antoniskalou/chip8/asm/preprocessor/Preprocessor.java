package com.antoniskalou.chip8.asm.preprocessor;

import com.antoniskalou.chip8.asm.AssemblyException;
import com.antoniskalou.chip8.asm.SourceLine;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Preprocessor for CHIP-8 assembly files. Will resolve {@code .include} directives
 * and fetch relevant files to be provided to the {@link com.antoniskalou.chip8.asm.parser.Parser}.
 */
public final class Preprocessor {
    private Preprocessor() {
    }

    /**
     * Process a file, returning a list of {@link SourceLine}.
     *
     * @param sourcePath the path of the source file.
     * @param dirs       the directories to include in the search path.
     * @return a list of {@link SourceLine}.
     * @throws IOException       if the file is missing, can not be read, or is a
     *                           directory.
     * @throws AssemblyException if a {@code .include} is not found or if it
     *                           uses an invalid format.
     */
    public static List<SourceLine> process(Path sourcePath, List<Path> dirs) throws IOException {
        var lines = Files.readAllLines(sourcePath);
        var sources = new ArrayList<SourceLine>(lines.size());

        for (int i = 0; i < lines.size(); i++) {
            var original = lines.get(i);
            var content = removeComments(original);

            if (content.startsWith(".include")) {
                try {
                    sources.addAll(parseInclude(content, dirs));
                } catch (IOException | IllegalArgumentException e) {
                    throw new AssemblyException(sourcePath, i + 1, original, e);
                }
                continue;
            }

            sources.add(new SourceLine(sourcePath, i + 1, original, content));
        }

        return sources;
    }

    private static String removeComments(String line) {
        return line.replaceFirst(";.*$", "").strip();
    }

    private static List<SourceLine> parseInclude(String content, List<Path> dirs) throws IOException {
        var parts = content.split("\\s+", 2);

        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid .include format: no path specified as parameter");
        }

        var wantedPath = Path.of(parts[1]);
        var foundPath = searchForInclude(wantedPath, dirs);
        if (foundPath == null) {
            throw new IOException("Could not find .include file: " + wantedPath);
        }

        return process(foundPath, dirs);
    }

    private static @Nullable Path searchForInclude(Path sourceFile, List<Path> dirs) throws IOException {
        var found = dirs.stream()
                .map(dir -> dir.resolve(sourceFile).normalize())
                .filter(Files::isRegularFile)
                .toList();

        if (found.size() > 1) {
            throw new IOException("Duplicate include files for " + sourceFile + ": " + found);
        }

        return found.isEmpty() ? null : found.getFirst();
    }
}
