#!/usr/bin/env groovy
// vars/retryWithCondition.groovy
// Retries a closure only when a specific condition (predicate) is met on the exception
//
// Usage:
//   retryWithCondition(
//       maxRetries: 5,
//       condition: { exception -> exception.message.contains('timeout') }
//   ) {
//       sh 'curl -f https://unreliable-api.com/data'
//   }

def call(Map config = [:], Closure body) {
    def maxRetries = config.get('maxRetries', 3) as Integer
    def initialDelay = config.get('initialDelay', 1000) as Long
    def backoffMultiplier = config.get('backoffMultiplier', 2.0) as Double
    def maxDelay = config.get('maxDelay', 30000) as Long
    def condition = config.get('condition', { true }) as Closure

    int totalAttempts = maxRetries + 1
    Exception lastException = null

    for (int attempt = 1; attempt <= totalAttempts; attempt++) {
        try {
            echo "[retryWithCondition] Attempt ${attempt}/${totalAttempts}..."
            def result = body()
            if (attempt > 1) {
                echo "[retryWithCondition] Succeeded on attempt ${attempt} after previous failures"
            }
            return result
        } catch (Exception e) {
            lastException = e
            echo "[retryWithCondition] Attempt ${attempt}/${totalAttempts} failed: ${e.message}"

            // Check condition
            if (!condition(e)) {
                echo "[retryWithCondition] Condition not met for retry. Failing immediately."
                throw e
            }

            if (attempt >= totalAttempts) {
                break
            }

            long delay = Math.min(
                (initialDelay * Math.pow(backoffMultiplier, attempt - 1)) as Long,
                maxDelay
            )
            echo "[retryWithCondition] Retrying in ${delay}ms..."
            sleep(time: delay, unit: 'MILLISECONDS')
        }
    }

    error("[retryWithCondition] All ${totalAttempts} attempts failed. Last error: ${lastException?.message}")
}
