package com.agro.projectmonitoring.exception;

import java.util.Map;

public class ProjectSubmissionException extends RuntimeException {
    private final Map<String, String> errors;

    public ProjectSubmissionException(Map<String, String> errors) {
        super("Resolve project validation errors before submission");
        this.errors = Map.copyOf(errors);
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
