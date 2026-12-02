package com.claudiumeiu.tidybalance_backend.file.file_validation.exception;

public class EmptyFileException extends RuntimeException {

    public EmptyFileException() {
        super("Empty file not allowed");
    }

}
