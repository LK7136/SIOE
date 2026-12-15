package com.hellmetz.festival.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class RegleMetierException extends RuntimeException {

    public RegleMetierException(String message) {
        super(message);
    }

    public RegleMetierException(String message, Throwable cause) {
        super(message, cause);
    }
}