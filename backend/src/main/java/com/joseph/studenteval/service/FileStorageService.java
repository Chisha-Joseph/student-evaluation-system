package com.joseph.studenteval.service;

import com.joseph.studenteval.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

/**
 * Stores supporting attachments on the local disk (the topic requires local storage,
 * not cloud object storage) and returns a relative URL the browser can open.
 */
@Service
public class FileStorageService {

    private static final List<String> ALLOWED_EXTENSIONS =
            List.of("pdf", "png", "jpg", "jpeg", "gif", "doc", "docx", "xls", "xlsx", "zip");

    private final Path uploadDir;

    public FileStorageService(@Value("${app.upload-dir:./uploads}") String uploadDir) throws IOException {
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(this.uploadDir);
    }

    public record StoredFile(String url, String originalName) {
    }

    public StoredFile store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Please choose a file to upload");
        }
        String original = StringUtils.cleanPath(
                file.getOriginalFilename() == null ? "attachment" : file.getOriginalFilename());
        String extension = StringUtils.getFilenameExtension(original);
        if (extension == null || !ALLOWED_EXTENSIONS.contains(extension.toLowerCase())) {
            throw new BusinessException("Unsupported file type. Allowed: " + String.join(", ", ALLOWED_EXTENSIONS));
        }
        String stored = UUID.randomUUID() + "." + extension.toLowerCase();
        try {
            Files.copy(file.getInputStream(), this.uploadDir.resolve(stored), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new BusinessException("Could not save the file: " + ex.getMessage());
        }
        return new StoredFile("/uploads/" + stored, original);
    }
}
