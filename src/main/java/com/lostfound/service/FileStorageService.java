package com.lostfound.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

/** Saves images in the local "uploads" folder. */
@Service
public class FileStorageService {

    private static final Map<String, String> ALLOWED = Map.of(
            "image/jpeg", ".jpg",
            "image/jpg", ".jpg",
            "image/pjpeg", ".jpg",
            "image/png", ".png",
            "image/x-png", ".png",
            "image/webp", ".webp",
            "image/gif", ".gif");

    private final Path uploadDir;

    public FileStorageService(@Value("${app.upload-dir:uploads}") String dir) throws IOException {
        this.uploadDir = Paths.get(dir).toAbsolutePath().normalize();
        Files.createDirectories(uploadDir);
    }

    public Path getUploadDir() {
        return uploadDir;
    }

    /** Returns the public URL path like /uploads/abc.jpg, or null if no file was sent. */
    public String store(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            return null;
        }
        String ct = file.getContentType() == null ? "" : file.getContentType().toLowerCase(java.util.Locale.ROOT);
        String ext = ALLOWED.get(ct);
        if (ext == null && file.getOriginalFilename() != null) {
            String orig = file.getOriginalFilename().toLowerCase(java.util.Locale.ROOT);
            if (orig.endsWith(".jpg") || orig.endsWith(".jpeg")) ext = ".jpg";
            else if (orig.endsWith(".png")) ext = ".png";
            else if (orig.endsWith(".webp")) ext = ".webp";
            else if (orig.endsWith(".gif")) ext = ".gif";
        }
        if (ext == null) {
            throw new IllegalArgumentException("Only JPG, PNG, WEBP or GIF images can be uploaded.");
        }
        String filename = UUID.randomUUID() + ext;   // never use the user's filename (security)
        Files.copy(file.getInputStream(), uploadDir.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
        return "/uploads/" + filename;
    }
}
