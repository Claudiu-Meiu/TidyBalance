package com.claudiumeiu.tidybalance_backend.file.file_validation.exception;

public class MimeTypeNotAllowedException extends RuntimeException {

    public MimeTypeNotAllowedException() {
        super("MIME type not allowed");
    }

}
