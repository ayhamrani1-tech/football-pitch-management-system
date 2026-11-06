package com.fpms.service;

import com.fpms.config.AppProperties;
import com.fpms.exception.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

/** Stores uploaded pitch images on the local file system and serves them under /uploads/**. */
@Service
public class ImageStorageService {

    public static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final Map<String, String> ALLOWED = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp");

    private final Path root;

    public ImageStorageService(AppProperties props) {
        String dir = props.uploads() == null || props.uploads().dir() == null ? "./data/uploads" : props.uploads().dir();
        this.root = Paths.get(dir).toAbsolutePath().normalize();
    }

    public Path getRoot() {
        return root;
    }

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("FILE_REQUIRED", "Please choose an image file to upload");
        }
        if (file.getSize() > MAX_BYTES) {
            throw ApiException.badRequest("FILE_TOO_LARGE", "The uploaded file exceeds the 5 MB limit");
        }
        String ext = ALLOWED.get(file.getContentType() == null ? "" : file.getContentType().toLowerCase());
        if (ext == null) {
            throw ApiException.badRequest("UNSUPPORTED_FILE_TYPE", "Only JPEG, PNG and WEBP images are allowed");
        }
        try (InputStream in = file.getInputStream()) {
            byte[] head = in.readNBytes(12);
            if (!matchesSignature(head, ext)) {
                throw ApiException.badRequest("UNSUPPORTED_FILE_TYPE", "The file content is not a valid image");
            }
            Files.createDirectories(root);
            String name = "pitch-" + UUID.randomUUID() + ext;
            Path target = root.resolve(name).normalize();
            try (InputStream all = file.getInputStream()) {
                Files.copy(all, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/uploads/" + name;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not store uploaded file", ex);
        }
    }

    public void deleteIfLocal(String url) {
        if (url == null || !url.startsWith("/uploads/")) {
            return;
        }
        Path target = root.resolve(url.substring("/uploads/".length())).normalize();
        if (!target.startsWith(root)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
            // A missing file is not an error for the caller.
        }
    }

    static boolean matchesSignature(byte[] h, String ext) {
        if (h.length < 4) {
            return false;
        }
        return switch (ext) {
            case ".jpg" -> (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8;
            case ".png" -> (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G';
            case ".webp" -> h.length >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                    && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P';
            default -> false;
        };
    }
}
