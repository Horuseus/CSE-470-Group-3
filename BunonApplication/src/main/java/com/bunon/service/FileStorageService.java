package com.bunon.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/** Saves uploaded pictures into the "uploads" folder and gives back the new file name. */
@Service
public class FileStorageService {

    private final Path uploadDir;
    private final Path privateDir;      // NEW: NID photos. NOT served at /uploads/**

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

    /** For sensitive files (NID photos). Only an administrator endpoint may read them back. */
    public String savePrivate(MultipartFile file) throws IOException {
        return store(file, privateDir);
    }

    public Path privatePath(String fileName) {
        Path path = privateDir.resolve(fileName).normalize();
        if (!path.startsWith(privateDir)) {
            throw new IllegalArgumentException("Invalid file name.");
        }
        return path;
    }

    private String store(MultipartFile file, Path dir) throws IOException {
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.')) : "";
        if (!ext.matches("\\.(jpg|jpeg|png|gif)")) {
            throw new IOException("Please upload a JPG, PNG or GIF picture.");
        }
        String newName = UUID.randomUUID() + ext;        // random name so files never clash
        Files.copy(file.getInputStream(), dir.resolve(newName));
        return newName;
    }

    public Path getUploadDir() { return uploadDir; }
}