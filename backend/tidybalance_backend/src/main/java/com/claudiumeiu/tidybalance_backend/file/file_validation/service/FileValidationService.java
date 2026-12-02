package com.claudiumeiu.tidybalance_backend.file.file_validation.service;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Set;

import org.apache.tika.Tika;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import com.claudiumeiu.tidybalance_backend.file.file_validation.exception.EmptyFileException;
import com.claudiumeiu.tidybalance_backend.file.file_validation.exception.FileExtensionDoesNotMatchMimeTypeException;
import com.claudiumeiu.tidybalance_backend.file.file_validation.exception.FileSizeTooBigException;
import com.claudiumeiu.tidybalance_backend.file.file_validation.exception.FilenameNotAllowedException;
import com.claudiumeiu.tidybalance_backend.file.file_validation.exception.MimeTypeNotAllowedException;
import com.claudiumeiu.tidybalance_backend.file.file_validation.model.FileTypeEnum;

@Service
public class FileValidationService {

    private static final long MAX_IMAGE_FILE_SIZE = 1_048_576L;
    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> IMAGE_MIME_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    private final Tika tika = new Tika();

    public void validate(MultipartFile file, FileTypeEnum fileTypeEnum) {
        if (file == null || file.isEmpty()) {
            throw new EmptyFileException();
        }

        String filename = file.getOriginalFilename();

        validateFileSize(file, fileTypeEnum);
        validateFilename(filename, fileTypeEnum);
        validateFileContent(file, filename, fileTypeEnum);
    }

    private void validateFileSize(MultipartFile file, FileTypeEnum fileTypeEnum) {
        switch (fileTypeEnum) {
            case IMAGE:
                if (file.getSize() > MAX_IMAGE_FILE_SIZE) {
                    throw new FileSizeTooBigException("Image size is too big");
                }
                break;
        }
    }

    private void validateFilename(String filename, FileTypeEnum fileTypeEnum) {
        if (filename == null || filename.isBlank()) {
            throw new FilenameNotAllowedException("Invalid filename");
        }

        if (filename.indexOf('\0') >= 0) {
            throw new FilenameNotAllowedException("Null byte detected");
        }

        if (filename.contains(":")) {
            throw new FilenameNotAllowedException("Colon not allowed");
        }

        Set<String> allowedExtensions = switch (fileTypeEnum) {
            case IMAGE -> IMAGE_EXTENSIONS;
        };

        String extension = extractNormalizedExtension(filename);

        if (!allowedExtensions.contains(extension)) {
            throw new FilenameNotAllowedException("Extension not allowed");
        }
    }

    private void validateFileContent(MultipartFile file, String filename, FileTypeEnum fileTypeEnum) {
        String extension = extractNormalizedExtension(filename);
        String mediaType;

        Set<String> allowedMimeTypes = switch (fileTypeEnum) {
            case IMAGE -> IMAGE_MIME_TYPES;
        };

        try (InputStream inputStream = file.getInputStream()) {
            mediaType = tika.detect(inputStream);
        } catch (IOException e) {
            throw new RuntimeException("Could not detect file MIME type", e);
        }

        if (!allowedMimeTypes.contains(mediaType)) {
            throw new MimeTypeNotAllowedException();
        }

        boolean extensionMatchesMimeType = switch (fileTypeEnum) {
            case IMAGE -> switch (extension) {
                case "jpg", "jpeg" -> mediaType.equals("image/jpeg");
                case "png" -> mediaType.equals("image/png");
                case "webp" -> mediaType.equals("image/webp");
                default -> false;
            };
        };

        if (!extensionMatchesMimeType) {
            throw new FileExtensionDoesNotMatchMimeTypeException();
        }
    }

    private String extractNormalizedExtension(String filename) {
        String extension = StringUtils.getFilenameExtension(filename);

        if (extension == null) {
            throw new IllegalArgumentException("Missing extension");
        }

        return extension.toLowerCase(Locale.ROOT);
    }
}
