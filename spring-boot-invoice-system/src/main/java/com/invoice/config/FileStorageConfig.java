package com.invoice.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * File Storage Configuration
 * Creates upload directories on application startup.
 */
@Configuration
public class FileStorageConfig {

    @Value("${file.upload-dir}")
    private String uploadDir;

    /**
     * Create upload directories if they don't exist
     */
    @PostConstruct
    public void init() {
        try {
            Path uploadPath = Paths.get(uploadDir);
            Path generatedPath = Paths.get(uploadDir, "generated");
            Path uploadedPath = Paths.get(uploadDir, "uploaded");

            // Create directories
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            if (!Files.exists(generatedPath)) {
                Files.createDirectories(generatedPath);
            }
            if (!Files.exists(uploadedPath)) {
                Files.createDirectories(uploadedPath);
            }

            System.out.println("File storage directories initialized at: " + uploadPath.toAbsolutePath());
        } catch (IOException e) {
            throw new RuntimeException("Could not create upload directories", e);
        }
    }
}
