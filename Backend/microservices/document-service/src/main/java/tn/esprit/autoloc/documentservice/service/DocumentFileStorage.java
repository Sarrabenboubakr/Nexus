package tn.esprit.autoloc.documentservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class DocumentFileStorage {

    private final Path root;
    private final long maxSizeBytes;
    private final Set<String> allowedExtensions;

    public DocumentFileStorage(
            @Value("${document.upload.storage-directory:uploads/documents}") String storageDirectory,
            @Value("${document.upload.max-size-bytes:10485760}") long maxSizeBytes,
            @Value("${document.upload.allowed-extensions:pdf,doc,docx,xls,xlsx,ppt,pptx,txt,png,jpg,jpeg}")
            String allowedExtensions) {
        this.root = Path.of(storageDirectory).toAbsolutePath().normalize();
        this.maxSizeBytes = maxSizeBytes;
        this.allowedExtensions = Stream.of(allowedExtensions.split(","))
                .map(String::trim)
                .map(String::toLowerCase)
                .filter(extension -> !extension.isBlank())
                .collect(Collectors.toUnmodifiableSet());
    }

    public StoredFile store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A non-empty file is required");
        }
        if (file.getSize() > maxSizeBytes) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "File exceeds the configured limit");
        }

        String originalName = file.getOriginalFilename();
        String extension = extensionOf(originalName);
        if (!allowedExtensions.contains(extension)) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "File extension is not allowed");
        }

        String storageKey = UUID.randomUUID() + "." + extension;
        Path destination = resolve(storageKey);
        try {
            Files.createDirectories(root);
            byte[] content = file.getBytes();
            Files.write(destination, content);
            return new StoredFile(storageKey, content.length, sha256(content), extension);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to store uploaded file", e);
        }
    }

    public Resource load(String storageKey) {
        Path path = resolve(storageKey);
        if (!Files.isRegularFile(path)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Stored file not found");
        }
        return new FileSystemResource(path);
    }

    public void delete(String storageKey) {
        try {
            Files.deleteIfExists(resolve(storageKey));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to remove stored file", e);
        }
    }

    private Path resolve(String storageKey) {
        Path resolved = root.resolve(storageKey).normalize();
        if (!resolved.startsWith(root)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid storage key");
        }
        return resolved;
    }

    private String extensionOf(String filename) {
        if (filename == null) {
            return "";
        }
        int separator = Math.max(filename.lastIndexOf('/'), filename.lastIndexOf('\\'));
        String baseName = filename.substring(separator + 1);
        int dot = baseName.lastIndexOf('.');
        return dot < 0 || dot == baseName.length() - 1 ? "" : baseName.substring(dot + 1).toLowerCase();
    }

    private String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }

    public record StoredFile(String storageKey, long size, String sha256, String extension) {
    }
}