package com.quickhire.file.storage.impl;

import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageException;
import com.quickhire.file.exception.FileNotFoundException;
import com.quickhire.file.exception.FileStorageException;
import com.quickhire.file.storage.StorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;

@Service
@ConditionalOnProperty(name = "storage.provider", havingValue = "gcs")
public class GCSStorageServiceImpl implements StorageService {

    private final Storage storage;
    private final String bucketName;
    private final String publicBaseUrl;

    public GCSStorageServiceImpl(
            Storage storage,
            @Value("${storage.gcs.bucket}") String bucketName,
            @Value("${storage.gcs.public-base-url:}") String publicBaseUrl) {
        this.storage = storage;
        this.bucketName = bucketName;
        this.publicBaseUrl = publicBaseUrl == null ? "" : publicBaseUrl.strip();
    }

    @Override
    public String uploadFile(MultipartFile file, String folder) throws IOException {
        String originalFilename = StringUtils.cleanPath(
                Objects.requireNonNullElse(file.getOriginalFilename(), "file"));

        if (originalFilename.contains("..")) {
            throw new FileStorageException("Invalid file name: " + originalFilename);
        }

        String normalizedFolder = normalizeObjectName(folder);
        String objectName = normalizedFolder + "/" + UUID.randomUUID() + "_" + originalFilename;
        BlobInfo blobInfo = BlobInfo.newBuilder(BlobId.of(bucketName, objectName))
                .setContentType(file.getContentType())
                .build();

        try (InputStream inputStream = file.getInputStream()) {
            storage.createFrom(blobInfo, inputStream);
            return buildFileUrl(objectName);
        } catch (StorageException ex) {
            throw new FileStorageException("Failed to upload file to Cloud Storage", ex);
        }
    }

    @Override
    public void deleteFile(String fileUrl) {
        String objectName = extractObjectName(fileUrl);
        try {
            storage.delete(BlobId.of(bucketName, objectName));
        } catch (StorageException ex) {
            throw new FileStorageException("Failed to delete file from Cloud Storage", ex);
        }
    }

    @Override
    public Resource downloadFile(String filePath) {
        String objectName = extractObjectName(filePath);

        try {
            Blob blob = storage.get(BlobId.of(bucketName, objectName));
            if (blob == null || !blob.exists()) {
                throw new FileNotFoundException("File not found: " + objectName);
            }

            byte[] content = blob.getContent();
            String filename = objectName.substring(objectName.lastIndexOf('/') + 1);

            return new ByteArrayResource(content) {
                @Override
                public String getFilename() {
                    return filename;
                }
            };
        } catch (StorageException ex) {
            throw new FileStorageException("Failed to download file from Cloud Storage", ex);
        }
    }

    private String buildFileUrl(String objectName) {
        String encodedObjectName = encodeObjectName(objectName);
        if (publicBaseUrl.isBlank()) {
            return "https://storage.googleapis.com/" + bucketName + "/" + encodedObjectName;
        }
        if (publicBaseUrl.endsWith("=") || publicBaseUrl.endsWith("?")) {
            return publicBaseUrl + URLEncoder.encode(objectName, StandardCharsets.UTF_8);
        }
        return publicBaseUrl.replaceAll("/+$", "") + "/" + encodedObjectName;
    }

    private String extractObjectName(String value) {
        if (value == null || value.isBlank()) {
            throw new FileStorageException("File path cannot be empty");
        }

        String objectName = value.strip();
        if (!publicBaseUrl.isBlank() && objectName.startsWith(publicBaseUrl)) {
            objectName = objectName.substring(publicBaseUrl.length());
        } else {
            String gcsPrefix = "https://storage.googleapis.com/" + bucketName + "/";
            if (objectName.startsWith(gcsPrefix)) {
                objectName = objectName.substring(gcsPrefix.length());
            }
        }

        objectName = URLDecoder.decode(objectName, StandardCharsets.UTF_8)
                .replaceFirst("^/+", "");

        return normalizeObjectName(objectName);
    }

    private String normalizeObjectName(String objectName) {
        String normalized = objectName.replace('\\', '/').replaceAll("^/+|/+$", "");
        if (normalized.isBlank() || normalized.contains("..")) {
            throw new FileStorageException("Invalid Cloud Storage object path");
        }
        return normalized;
    }

    private String encodeObjectName(String objectName) {
        return URLEncoder.encode(objectName, StandardCharsets.UTF_8)
                .replace("+", "%20")
                .replace("%2F", "/");
    }
}
