package com.quickhire.file.service.impl;

import com.quickhire.file.client.UserServiceClient;
import com.quickhire.file.dto.FileUploadResponse;
import com.quickhire.file.exception.FileStorageException;
import com.quickhire.file.service.FileService;
import com.quickhire.file.storage.StorageService;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@Service
public class FileServiceImpl implements FileService {

    private final StorageService storageService;
    private final UserServiceClient userServiceClient;

    // Constructor - Lombok @RequiredArgsConstructor නැතුව
    public FileServiceImpl(
            StorageService storageService,
            UserServiceClient userServiceClient) {

        this.storageService = storageService;
        this.userServiceClient = userServiceClient;
    }

    // =========================
    // Upload Resume
    // =========================
    @Override
    public FileUploadResponse uploadResume(
            MultipartFile file,
            String userId) throws IOException {

        // Check user exists
        try {

            Long id = Long.parseLong(userId);

            userServiceClient.getUserById(id);

        } catch (NumberFormatException e) {

            throw new FileStorageException(
                    "Invalid user ID: " + userId
            );

        } catch (Exception e) {

            throw new FileStorageException(
                    "User not found with id: " + userId
            );
        }

        // Validate resume
        validateFile(
                file,
                Arrays.asList(
                        "application/pdf",
                        "application/msword",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                )
        );

        // Save file
        String url = storageService.uploadFile(
                file,
                "resumes/" + userId
        );

        // Create response WITHOUT Lombok builder
        FileUploadResponse response = new FileUploadResponse();

        response.setUrl(url);
        response.setFileName(file.getOriginalFilename());
        response.setFileType(file.getContentType());
        response.setFileSize(file.getSize());

        return response;
    }

    // =========================
    // Upload Logo
    // =========================
    @Override
    public FileUploadResponse uploadLogo(
            MultipartFile file,
            String companyId) throws IOException {

        // Check user/company exists
        try {

            Long id = Long.parseLong(companyId);

            userServiceClient.getUserById(id);

        } catch (NumberFormatException e) {

            throw new FileStorageException(
                    "Invalid company ID: " + companyId
            );

        } catch (Exception e) {

            throw new FileStorageException(
                    "User/Company not found with id: " + companyId
            );
        }

        // Validate logo
        validateFile(
                file,
                Arrays.asList(
                        "image/jpeg",
                        "image/png",
                        "image/webp"
                )
        );

        // Save file
        String url = storageService.uploadFile(
                file,
                "logos/" + companyId
        );

        // Create response WITHOUT Lombok builder
        FileUploadResponse response = new FileUploadResponse();

        response.setUrl(url);
        response.setFileName(file.getOriginalFilename());
        response.setFileType(file.getContentType());
        response.setFileSize(file.getSize());

        return response;
    }

    // =========================
    // Delete File
    // =========================
    @Override
    public void deleteFile(String fileUrl) {

        if (fileUrl == null || fileUrl.trim().isEmpty()) {

            throw new FileStorageException(
                    "File URL cannot be empty"
            );
        }

        storageService.deleteFile(fileUrl);
    }

    // =========================
    // Download File
    // =========================
    @Override
    public Resource downloadFile(
            String filePath) throws IOException {

        if (filePath == null || filePath.trim().isEmpty()) {

            throw new FileStorageException(
                    "File path cannot be empty"
            );
        }

        return storageService.downloadFile(filePath);
    }

    // =========================
    // File Validation
    // =========================
    private void validateFile(
            MultipartFile file,
            List<String> allowedTypes) {

        if (file == null || file.isEmpty()) {

            throw new FileStorageException(
                    "File is empty"
            );
        }

        String contentType = file.getContentType();

        if (contentType == null ||
                !allowedTypes.contains(contentType)) {

            throw new FileStorageException(
                    "File type not allowed: " + contentType
            );
        }

        // Maximum 10 MB
        long maxFileSize = 10L * 1024 * 1024;

        if (file.getSize() > maxFileSize) {

            throw new FileStorageException(
                    "File exceeds 10MB limit"
            );
        }
    }
}