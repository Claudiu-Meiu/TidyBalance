package com.claudiumeiu.tidybalance_backend.file.file_processing.exception;

public class ImageDimensionsTooLargeException extends RuntimeException {

    public ImageDimensionsTooLargeException() {
        super("Image dimensions are too large");
    }

}
