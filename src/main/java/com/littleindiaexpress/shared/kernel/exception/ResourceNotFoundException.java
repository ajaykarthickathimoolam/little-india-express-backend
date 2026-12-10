package com.littleindiaexpress.shared.kernel.exception;

public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(String message) {
        super("NOT_FOUND", message);
    }
}
