package com.agro.projectmonitoring.exception;


public class ResendCooldownException
        extends RuntimeException {

    public ResendCooldownException(String message) {
        super(message);
    }
}