package com.bunon.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class FileStorageService {

    private final Path uploadDir;
    private final Path privateDir;

    public FileStorageService(@Value("${bunon.upload-dir}") String dir,
                              @Value("${bunon.private-dir:private-uploads}") String privateDirName) throws IOException {
        this.uploadDir = Paths.get(dir).toAbsolutePath();
        this.privateDir = Paths.get(privateDirName).toAbsolutePath();
        Files.createDirectories(uploadDir);
        Files.createDirectories(privateDir);
    }

    public String save(MultipartFile file) throws IOException {
        return store(file, uploadDir);
    }

    public String savePrivate(MultipartFile file) throws IOException {
        return store(file, privateDir);
    }

    public Path publicPath(String fileName) {
        Path path = uploadDir.resolve(fileName).normalize();
        if (!path.startsWith(uploadDir)) {
            throw new IllegalArgumentException("Invalid file name.");
        }
        return path;
    }

    public Path privatePath(String fileName) {
        Path path = privateDir.resolve(fileName).normalize();
        if (!path.startsWith(privateDir)) {
            throw new IllegalArgumentException("Invalid file name.");
        }
        return path;
    }

    public void delete(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(publicPath(fileName));
        } catch (Exception ignored) {
        }
    }

    private String store(MultipartFile file, Path dir) throws IOException {
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.')) : "";
        if (!ext.matches("\\.(jpg|jpeg|png|gif)")) {
            throw new IOException("Please upload a JPG, PNG or GIF picture.");
        }
        String newName = UUID.randomUUID() + ext;
        Files.copy(file.getInputStream(), dir.resolve(newName));
        return newName;
    }

    public Path getUploadDir() { return uploadDir; }
}
