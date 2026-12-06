package org.jenkinsci.lib

/**
 * Configuration class for retry behavior.
 *
 * Provides fine-grained control over how retries are performed,
 * including backoff strategies, exception filtering, and callbacks.
 */
class RetryConfig implements Serializable {

    private static final long serialVersionUID = 1L

    /** Maximum number of retry attempts (not counting the initial attempt) */
    Integer maxRetries = 3

    /** Initial delay in milliseconds before the first retry */
    Long initialDelay = 1000L

    /** Maximum delay cap in milliseconds (for exponential backoff) */
    Long maxDelay = 60000L

    /** Multiplier applied to delay for exponential backoff */
    Double backoffMultiplier = 2.0d

    /** Whether to use exponential backoff (true) or fixed delay (false) */
    Boolean useExponentialBackoff = true

    /**
     * List of exception classes that should trigger a retry.
     * If empty, all exceptions trigger retries.
     * If non-empty, only matching exceptions trigger retries.
     */
    List<Class> retryOnExceptions = []

    /** Message to display when all retries are exhausted */
    String failMessage = 'All retry attempts exhausted'

    /** Optional message to display on success */
    String successMessage = null

    /**
     * Optional callback invoked before each retry.
     * Receives: (int attemptNumber, Exception lastException, long nextDelayMs)
     */
    Closure onRetry = null

    /** Whether to add random jitter to delay times to prevent thundering herd */
    Boolean jitter = false

    /**
     * Calculate the delay for a given attempt number.
     *
     * @param attempt The current attempt number (1-based)
     * @return delay in milliseconds
     */
    Long calculateDelay(int attempt) {
        long delay

        if (useExponentialBackoff) {
            delay = (initialDelay * Math.pow(backoffMultiplier, attempt - 1)) as Long
        } else {
            delay = initialDelay
        }

        // Cap at maxDelay
        delay = Math.min(delay, maxDelay)

        // Add jitter if enabled (±25% randomization)
        if (jitter) {
            long jitterRange = (delay * 0.25) as Long
            long jitterValue = (Math.random() * 2 * jitterRange) as Long - jitterRange
            delay = Math.max(0, delay + jitterValue)
        }

        return delay
    }

    /**
     * Determine if a given exception should trigger a retry.
     *
     * @param exception The exception that was thrown
     * @return true if the retry should proceed
     */
    boolean shouldRetryOn(Exception exception) {
        if (retryOnExceptions == null || retryOnExceptions.isEmpty()) {
            return true
        }
        return retryOnExceptions.any { Class exClass ->
            exClass.isInstance(exception)
        }
    }

    @Override
    String toString() {
        return "RetryConfig(maxRetries=${maxRetries}, initialDelay=${initialDelay}ms, " +
               "maxDelay=${maxDelay}ms, backoffMultiplier=${backoffMultiplier}, " +
               "exponential=${useExponentialBackoff}, jitter=${jitter})"
    }
}
