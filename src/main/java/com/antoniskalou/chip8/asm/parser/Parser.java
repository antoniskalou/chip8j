package com.antoniskalou.chip8.asm.parser;

import com.antoniskalou.chip8.asm.SourceLine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public final class Parser {
    private Parser() {

    }

    public static ParsedProgram parse(String source) {
        var lines = parseLines(source)
                .stream()
                .map(sourceLine ->
                        new ParsedLine(sourceLine, null, null))
                .toList();

        return new ParsedProgram(lines, new HashMap<>());
    }

    public static List<SourceLine> parseLines(String source) {
        var lines = source.lines().toList();

        var sources = new ArrayList<SourceLine>(lines.size());
        for (int i = 0; i < lines.size(); i++) {
            var original = lines.get(i);
            var content = original.replaceFirst(";.*$", "").strip();
            sources.add(new SourceLine(i + 1, original, content));
        }
        return sources;
    }
}
