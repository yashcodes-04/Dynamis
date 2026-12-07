/**
 * Date: 2026-12-07
 * Syllabus: Lecture 3-4 - Custom Exceptions & Exception Propagation
 */
package com.gym.exception;

public class DietGenerationException extends GymException {
    public DietGenerationException(String message) {
        super(message);
    }

    public DietGenerationException(String message, Throwable cause) {
        super(message, cause);
    }
}
