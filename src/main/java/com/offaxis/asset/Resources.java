package com.offaxis.asset;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Loads shader/text/binary assets. Tries the classpath first (packaged jar / Gradle),
 *  then falls back to the {@code src/main/resources} tree on disk (e.g. running under
 *  {@code elide run} from the project root, where resources aren't on the classpath). */
public final class Resources {
    private Resources() {}

    public static String readString(String path) {
        return new String(readBytes(path), StandardCharsets.UTF_8);
    }

    public static byte[] readBytes(String path) {
        try (InputStream in = Resources.class.getResourceAsStream(path)) {
            if (in != null) return in.readAllBytes();
        } catch (IOException e) {
            throw new RuntimeException("Failed reading classpath resource " + path, e);
        }
        // Filesystem fallback: resolve against src/main/resources relative to the working directory.
        Path fs = Path.of("src/main/resources" + path);
        if (Files.isRegularFile(fs)) {
            try {
                return Files.readAllBytes(fs);
            } catch (IOException e) {
                throw new RuntimeException("Failed reading file resource " + fs, e);
            }
        }
        throw new IllegalArgumentException("Resource not found (classpath or " + fs + "): " + path);
    }
}
