package com.antoniskalou.chip8.vm;

import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * ROM loader for CHIP-8 programs.
 */
public final class Rom {
    /**
     * The address in memory that ROMs are written to.
     */
    public static final int BASE_ADDRESS = 0x200;

    private Rom() {
    }

    /**
     * Load a ROM from either a path or a URL, depending on what's contained in
     * the given string.
     *
     * @param pathOrUrl the path or URL to fetch from.
     * @return the raw bytes of the program.
     * @throws IOException if the file could not be loaded or the HTTP request fails.
     */
    public static byte[] load(String pathOrUrl) throws IOException {
        var url = toUrl(pathOrUrl);
        if (url != null) {
            return load(url);
        }
        return load(Path.of(pathOrUrl));
    }

    /**
     * Load a ROM from a URL over HTTP.
     *
     * @param url the URL to fetch from.
     * @return the raw bytes of the program.
     * @throws IOException if the HTTP request fails.
     */
    public static byte[] load(URI url) throws IOException {
        try (var client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.ALWAYS)
                .build()) {
            var request = HttpRequest.newBuilder(url).GET().build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());

            if (response.statusCode() != 200) {
                throw new IOException("Failed to download ROM: HTTP " + response.statusCode());
            }

            return response.body();
        } catch (InterruptedException e) {
            // rethrow, we shouldn't ever get this
            throw new RuntimeException(e);
        }
    }

    /**
     * Load a ROM from the filesystem.
     *
     * @param path the path to load the file from.
     * @return the raw bytes of the program.
     * @throws IOException if the file could not be loaded.
     */
    public static byte[] load(Path path) throws IOException {
        return Files.readAllBytes(path);
    }

    private static @Nullable URI toUrl(String input) {
        try {
            var uri = new URI(input);
            var scheme = uri.getScheme();
            var isUri = scheme != null && (
                    scheme.equalsIgnoreCase("http") ||
                            scheme.equalsIgnoreCase("https"));

            return isUri ? uri : null;
        } catch (URISyntaxException e) {
            return null;
        }
    }
}
