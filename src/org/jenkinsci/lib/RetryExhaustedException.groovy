package org.jenkinsci.lib

/**
 * Exception thrown when all retry attempts have been exhausted.
 * Wraps the last exception that caused the final failure.
 */
class RetryExhaustedException extends RuntimeException {

    private static final long serialVersionUID = 1L

    RetryExhaustedException(String message) {
        super(message)
    }

    RetryExhaustedException(String message, Throwable cause) {
        super(message, cause)
    }
}
