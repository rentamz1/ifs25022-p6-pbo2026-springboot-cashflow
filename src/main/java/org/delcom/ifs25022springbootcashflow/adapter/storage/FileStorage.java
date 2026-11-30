package org.delcom.ifs25022springbootcashflow.adapter.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public class FileStorage {
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".webp", ".pdf");
    private final Path uploadDirectory;

    public FileStorage(String uploadDirectory) {
        this.uploadDirectory = Path.of(uploadDirectory == null || uploadDirectory.isBlank()
                ? "uploads" : uploadDirectory);
    }

    public String store(Path source, String originalFilename) {
        try {
            Files.createDirectories(uploadDirectory);
            String extension = safeExtension(originalFilename);
            String filename = UUID.randomUUID() + extension;
            Path target = safeResolve(filename);
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            return filename;
        } catch (IOException exception) {
            throw new IllegalStateException("Gagal menyimpan berkas", exception);
        }
    }

    public void delete(String filename) {
        if (filename == null || filename.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(safeResolve(filename));
        } catch (IOException exception) {
            throw new IllegalStateException("Gagal menghapus berkas", exception);
        }
    }

    public Path resolve(String filename) {
        return safeResolve(filename);
    }

    public String getUploadDirectory() {
        return uploadDirectory.toString();
    }

    private String safeExtension(String originalFilename) {
        if (originalFilename == null) {
            return "";
        }
        int dot = originalFilename.lastIndexOf('.');
        if (dot < 0) {
            return "";
        }
        String extension = originalFilename.substring(dot).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Ekstensi berkas tidak didukung");
        }
        return extension;
    }

    private Path safeResolve(String filename) {
        if (filename == null || filename.isBlank()
                || !filename.matches("[A-Za-z0-9][A-Za-z0-9._-]*")) {
            throw new IllegalArgumentException("Nama berkas tidak valid");
        }
        Path root = uploadDirectory.toAbsolutePath().normalize();
        Path resolved = root.resolve(filename).normalize();
        if (!resolved.startsWith(root) || resolved.equals(root)) {
            throw new IllegalArgumentException("Lokasi berkas tidak valid");
        }
        return resolved;
    }
}
