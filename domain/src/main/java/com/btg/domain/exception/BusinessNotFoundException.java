package com.btg.domain.exception;

public class BusinessNotFoundException extends RuntimeException {
    public BusinessNotFoundException(String id, String message) {
        super(message + id);
    }
}
