package com.app.files.exception;

import com.app.platform.core.exception.AppException;
import org.springframework.http.HttpStatus;

public class FileSizeException extends AppException {

    public FileSizeException(String message) {
        super(message);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.PAYLOAD_TOO_LARGE;
    }
}
