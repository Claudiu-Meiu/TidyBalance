package com.claudiumeiu.tidybalance_backend.file.file_validation.exception;

public class FileExtensionDoesNotMatchMimeTypeException extends RuntimeException {

    public FileExtensionDoesNotMatchMimeTypeException() {
        super("File extension does not match MIME type");
    }

}
