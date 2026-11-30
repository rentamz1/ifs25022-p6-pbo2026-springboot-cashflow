package org.delcom.ifs25022springbootcashflow;

import java.nio.file.Files;
import java.nio.file.Path;

public final class DotEnv {
    private DotEnv() {
    }

    public static void load() {
        load(Path.of(".env"));
    }

    public static void load(Path envPath) {
        if (!Files.exists(envPath)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(envPath)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                int separator = trimmed.indexOf('=');
                if (separator <= 0) {
                    continue;
                }
                String key = trimmed.substring(0, separator).trim();
                String value = trimmed.substring(separator + 1).trim();
                if (System.getProperty(key) == null) {
                    System.setProperty(key, value);
                }
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Gagal memuat berkas .env", exception);
        }
    }
}
