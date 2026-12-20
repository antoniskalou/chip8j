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

public final class Rom {
    public static final int BASE_ADDRESS = 0x200;

    private Rom() {
    }

    public static byte[] load(String pathOrUrl) throws IOException {
        var url = toUrl(pathOrUrl);
        if (url != null) {
            return load(url);
        }
        return load(Path.of(pathOrUrl));
    }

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
