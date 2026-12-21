package com.eventeria.events.service;

import com.eventeria.common.config.UploadProperties;
import com.eventeria.common.exception.BadRequestException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PosterStorageService {

    static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final String URL_PREFIX = "/uploads/posters/";

    private final Path directory;

    public PosterStorageService(UploadProperties properties) {
        this.directory = properties.root().resolve("posters");
    }

    public String store(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BadRequestException("File is empty");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new MaxUploadSizeExceededException(MAX_BYTES);
        }
        try (InputStream in = file.getInputStream()) {
            byte[] header = in.readNBytes(12);
            String extension = detectExtension(header);
            Files.createDirectories(directory);
            String filename = UUID.randomUUID() + "." + extension;
            try (InputStream rest = file.getInputStream()) {
                Files.copy(rest, directory.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
            }
            return URL_PREFIX + filename;
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not store poster", ex);
        }
    }

    private static String detectExtension(byte[] h) {
        if (h.length >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (h.length >= 8 && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G'
                && h[4] == 0x0D && h[5] == 0x0A && h[6] == 0x1A && h[7] == 0x0A) {
            return "png";
        }
        if (h.length >= 12
                && "RIFF".equals(new String(Arrays.copyOfRange(h, 0, 4), StandardCharsets.US_ASCII))
                && "WEBP".equals(new String(Arrays.copyOfRange(h, 8, 12), StandardCharsets.US_ASCII))) {
            return "webp";
        }
        throw new BadRequestException("Only JPEG, PNG or WebP images are allowed");
    }
}
