package com.smartcampus.exception;

// ===== PART 5, TASK 5.2: Dependency Validation (422) =====

public class LinkedResourceNotFoundException extends RuntimeException {

    public LinkedResourceNotFoundException(String message) {
        super(message);
    }
}
