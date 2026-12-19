package com.antoniskalou.chip8.asm.preprocessor;

import com.antoniskalou.chip8.asm.AssemblyException;
import com.antoniskalou.chip8.asm.SourceLine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class Preprocessor {
    private Preprocessor() {
    }

    public static List<SourceLine> process(String source, Path sourcePath) {
        var lines = source.lines().toList();
        var sources = new ArrayList<SourceLine>(lines.size());

        for (int i = 0; i < lines.size(); i++) {
            var original = lines.get(i);
            var content = removeComments(original);

            if (content.contains(".include")) {
                try {
                    sources.addAll(parseInclude(content));
                } catch (IOException | IllegalArgumentException e) {
                    throw new AssemblyException(i + 1, original, sourcePath, e);
                }
                continue;
            }

            sources.add(new SourceLine(i + 1, original, content, sourcePath));
        }

        return sources;
    }

    private static List<SourceLine> parseInclude(String content) throws IOException {
        var parts = content.split("\\s+", 2);

        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid .include format: no path specified as parameter");
        }

        var path = Path.of(parts[1]);
        return process(Files.readString(path), path);
    }

    private static String removeComments(String line) {
        return line.replaceFirst(";.*$", "").strip();
    }
}
