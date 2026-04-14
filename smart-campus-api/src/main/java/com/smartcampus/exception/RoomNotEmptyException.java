package com.smartcampus.exception;

// ===== PART 5, TASK 5.1: Resource Conflict (409) =====

public class RoomNotEmptyException extends RuntimeException {

    public RoomNotEmptyException(String message) {
        super(message);
    }
}
