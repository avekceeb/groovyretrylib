package org.jenkinsci.lib

/**
 * Core retry handler that executes a closure with configurable retry logic.
 *
 * Supports:
 * - Fixed or exponential backoff
 * - Random jitter to prevent thundering herd
 * - Exception filtering (retry only on specific exception types)
 * - Custom callbacks on retry
 * - Comprehensive logging
 */
class RetryHandler implements Serializable {

    private static final long serialVersionUID = 1L

    private final RetryConfig config
    private final script  // Jenkins pipeline script context

    /**
     * @param config The retry configuration
     * @param script The Jenkins pipeline script context (for echo, sleep, etc.)
     */
    RetryHandler(RetryConfig config, Object script) {
        this.config = config
        this.script = script
    }

    /**
     * Execute the given closure with retry logic.
     *
     * @param body The closure to execute
     * @return The return value of the closure on success
     * @throws RuntimeException if all retries are exhausted
     */
    def execute(Closure body) {
        int totalAttempts = config.maxRetries + 1
        Exception lastException = null

        script.echo "[RetryHandler] Starting execution with config: ${config.toString()}"
        script.echo "[RetryHandler] Total attempts allowed: ${totalAttempts}"

        for (int attempt = 1; attempt <= totalAttempts; attempt++) {
            try {
                script.echo "[RetryHandler] Attempt ${attempt}/${totalAttempts}..."

                def result = body()

                // Success!
                if (attempt > 1) {
                    def msg = config.successMessage ?:
                              "[RetryHandler] Succeeded on attempt ${attempt}/${totalAttempts}"
                    script.echo msg
                } else {
                    script.echo "[RetryHandler] Succeeded on first attempt"
                }

                return result

            } catch (Exception e) {
                lastException = e

                script.echo "[RetryHandler] Attempt ${attempt}/${totalAttempts} failed: ${e.getClass().getSimpleName()}: ${e.message}"

                // Check if we should retry on this type of exception
                if (!config.shouldRetryOn(e)) {
                    script.echo "[RetryHandler] Exception type ${e.getClass().getSimpleName()} is not retryable. Failing immediately."
                    throw e
                }

                // Check if we have retries remaining
                if (attempt >= totalAttempts) {
                    break
                }

                // Calculate delay
                long delay = config.calculateDelay(attempt)

                // Invoke onRetry callback if provided
                if (config.onRetry != null) {
                    try {
                        config.onRetry(attempt, e, delay)
                    } catch (Exception callbackEx) {
                        script.echo "[RetryHandler] Warning: onRetry callback threw: ${callbackEx.message}"
                    }
                }

                script.echo "[RetryHandler] Waiting ${delay}ms before retry..."
                script.sleep(time: delay, unit: 'MILLISECONDS')
            }
        }

        // All retries exhausted
        def failMsg = config.failMessage ?: "All ${totalAttempts} attempts failed"
        script.echo "[RetryHandler] ${failMsg}"

        if (lastException != null) {
            throw new RetryExhaustedException(
                "${failMsg}. Last error: ${lastException.getClass().getSimpleName()}: ${lastException.message}",
                lastException
            )
        }

        throw new RetryExhaustedException(failMsg)
    }
}
