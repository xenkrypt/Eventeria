package com.eventeria.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eventeria.common.config.UploadProperties;
import com.eventeria.common.exception.BadRequestException;
import com.eventeria.events.service.PosterStorageService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

class PosterStorageServiceTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0};
    private static final byte[] WEBP = {'R', 'I', 'F', 'F', 1, 2, 3, 4, 'W', 'E', 'B', 'P', 'V', 'P', '8', ' '};

    @TempDir
    Path tempDir;

    private PosterStorageService storage;

    @BeforeEach
    void setUp() {
        storage = new PosterStorageService(new UploadProperties(tempDir.toString()));
    }

    private static MockMultipartFile file(byte[] content) {
        return new MockMultipartFile("file", "whatever.bin", "application/octet-stream", content);
    }

    @Test
    void storesSupportedImagesWithExtensionFromContent() throws IOException {
        assertThat(storage.store(file(PNG))).startsWith("/uploads/posters/").endsWith(".png");
        assertThat(storage.store(file(JPEG))).endsWith(".jpg");
        String webpUrl = storage.store(file(WEBP));
        assertThat(webpUrl).endsWith(".webp");

        Path saved = tempDir.resolve("posters").resolve(webpUrl.substring("/uploads/posters/".length()));
        assertThat(Files.readAllBytes(saved)).isEqualTo(WEBP);
    }

    @Test
    void rejectsUnsupportedContent() {
        assertThatThrownBy(() -> storage.store(file("GIF89a-not-allowed".getBytes())))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> storage.store(file("<svg></svg>".getBytes())))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsEmptyFile() {
        assertThatThrownBy(() -> storage.store(file(new byte[0]))).isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsFileOverFiveMegabytes() {
        byte[] big = new byte[5 * 1024 * 1024 + 1];
        System.arraycopy(PNG, 0, big, 0, PNG.length);

        assertThatThrownBy(() -> storage.store(file(big))).isInstanceOf(MaxUploadSizeExceededException.class);
    }
}
