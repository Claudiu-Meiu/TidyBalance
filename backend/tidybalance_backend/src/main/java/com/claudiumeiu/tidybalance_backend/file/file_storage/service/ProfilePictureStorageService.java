package com.claudiumeiu.tidybalance_backend.file.file_storage.service;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.claudiumeiu.tidybalance_backend.file.file_processing.service.ImageProcessingService;
import com.claudiumeiu.tidybalance_backend.file.file_storage.config.FileStorageProperties;
import com.claudiumeiu.tidybalance_backend.file.file_validation.model.FileTypeEnum;
import com.claudiumeiu.tidybalance_backend.file.file_validation.service.FileValidationService;

@Service
public class ProfilePictureStorageService {

    private final Path profilePictureRootLocation;
    private final FileValidationService fileValidationService;
    private final ImageProcessingService imageProcessingService;

    public ProfilePictureStorageService(FileStorageProperties fileStorageProperties,
            FileValidationService fileValidationService, ImageProcessingService imageProcessingService) {
        String location = fileStorageProperties.getProfilePictureLocation();

        if (location == null || location.isBlank()) {
            throw new IllegalArgumentException("Storage location can't be empty.");
        }

        this.profilePictureRootLocation = Paths.get(fileStorageProperties.getProfilePictureLocation())
                .toAbsolutePath()
                .normalize();

        this.fileValidationService = fileValidationService;
        this.imageProcessingService = imageProcessingService;

        init();
    }

    public void init() {
        try {
            Files.createDirectories(profilePictureRootLocation);
        } catch (IOException e) {
            throw new RuntimeException("Couldn't initialize the storage directory.", e);
        }
    }

    public void storeProfilePicture(MultipartFile file, String filename) {
        fileValidationService.validate(file, FileTypeEnum.IMAGE);

        Path destinationFile = resolveProfilePicturePath(filename);

        imageProcessingService.validateDimensions(file);
        BufferedImage image = imageProcessingService.decode(file);
        imageProcessingService.encodeWebp(image, destinationFile);
    }

    public Resource loadProfilePicture(String filename) {
        try {
            Path filePath = resolveProfilePicturePath(filename);
            Resource resource = new UrlResource(filePath.toUri());

            if (resource.exists() && resource.isReadable()) {
                return resource;
            } else {
                throw new RuntimeException("Could not read file: " + filename);
            }
        } catch (MalformedURLException e) {
            throw new RuntimeException("Error on file path: " + filename, e);
        }
    }

    public void deleteProfilePicture(String filename) {
        if (filename == null || filename.isBlank()) {
            return;
        }

        try {
            Path filePath = resolveProfilePicturePath(filename);

            if (Files.exists(filePath)) {
                Files.delete(filePath);
            }
        } catch (IOException e) {
            System.err.println("Could not delete profile picture: " + filename);
        }
    }

    private Path resolveProfilePicturePath(String filename) {
        if (filename == null || filename.isBlank()) {
            throw new IllegalArgumentException("Filename cannot be empty.");
        }

        Path filePath = profilePictureRootLocation
                .resolve(filename)
                .normalize();

        if (!filePath.startsWith(profilePictureRootLocation)) {
            throw new RuntimeException("Cannot access files outside current directory.");
        }

        return filePath;
    }
}