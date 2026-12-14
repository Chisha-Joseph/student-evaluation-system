package com.joseph.studenteval.exception;

/**
 * Business rule violation that should be shown to the user as a 400 response.
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
