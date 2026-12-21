package com.eventeria.common.config;

import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.uploads")
public record UploadProperties(String dir) {

    public Path root() {
        return Path.of(dir).toAbsolutePath().normalize();
    }
}
