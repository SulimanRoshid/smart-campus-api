package com.smartcampus.exception;

// ===== PART 5, TASK 5.3: State Constraint (403) =====

public class SensorUnavailableException extends RuntimeException {

    public SensorUnavailableException(String message) {
        super(message);
    }
}
