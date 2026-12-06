#!/usr/bin/env groovy
// vars/retryUntil.groovy
// Retries a closure until a condition is met or max retries exhausted
//
// Usage:
//   retryUntil(maxRetries: 10, initialDelay: 5000) {
//       def result = sh(script: 'curl -s https://api.example.com/health', returnStdout: true)
//       return result.trim() == 'healthy'
//   }

def call(Map config = [:], Closure body) {
    def maxRetries = config.get('maxRetries', 5) as Integer
    def initialDelay = config.get('initialDelay', 1000) as Long
    def backoffMultiplier = config.get('backoffMultiplier', 1.5) as Double
    def maxDelay = config.get('maxDelay', 30000) as Long

    def attempt = 0
    def result = null

    while (attempt < maxRetries) {
        attempt++
        try {
            result = body()
            if (result) {
                echo "[retryUntil] Condition met on attempt ${attempt}/${maxRetries}"
                return result
            }
            echo "[retryUntil] Attempt ${attempt}/${maxRetries} returned false, retrying..."
        } catch (Exception e) {
            echo "[retryUntil] Attempt ${attempt}/${maxRetries} threw exception: ${e.message}"
            if (attempt >= maxRetries) {
                throw e
            }
        }

        if (attempt < maxRetries) {
            def delay = Math.min(
                (initialDelay * Math.pow(backoffMultiplier, attempt - 1)) as Long,
                maxDelay
            )
            echo "[retryUntil] Waiting ${delay}ms before next attempt..."
            sleep(time: delay, unit: 'MILLISECONDS')
        }
    }

    error("[retryUntil] Condition not met after ${maxRetries} attempts")
}
