package com.antoniskalou.chip8;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Rom {
    public static final int BASE_ADDRESS = 0x200;

    public static byte[] load(Path path) throws IOException {
        return Files.readAllBytes(path);
    }
}
