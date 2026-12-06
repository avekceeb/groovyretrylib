#!/usr/bin/env groovy
// vars/retryHttp.groovy
// Specialized retry for HTTP requests with status code awareness
//
// Usage:
//   retryHttp(maxRetries: 5) {
//       httpRequest url: 'https://api.example.com/data', validResponseCodes: '200'
//   }
//
//   retryHttp(maxRetries: 3, retryStatusCodes: [502, 503, 504]) {
//       sh 'curl -f -s -o /dev/null -w "%{http_code}" https://api.example.com'
//   }

def call(Map config = [:], Closure body) {
    def maxRetries = config.get('maxRetries', 3) as Integer
    def initialDelay = config.get('initialDelay', 2000) as Long
    def backoffMultiplier = config.get('backoffMultiplier', 2.0) as Double
    def maxDelay = config.get('maxDelay', 60000) as Long
    def retryStatusCodes = config.get('retryStatusCodes', [408, 429, 500, 502, 503, 504]) as List<Integer>

    int totalAttempts = maxRetries + 1
    Exception lastException = null

    for (int attempt = 1; attempt <= totalAttempts; attempt++) {
        try {
            echo "[retryHttp] HTTP request attempt ${attempt}/${totalAttempts}..."
            def result = body()
            if (attempt > 1) {
                echo "[retryHttp] HTTP request succeeded on attempt ${attempt}"
            }
            return result
        } catch (Exception e) {
            lastException = e
            echo "[retryHttp] Attempt ${attempt}/${totalAttempts} failed: ${e.message}"

            if (attempt >= totalAttempts) {
                break
            }

            long delay = Math.min(
                (initialDelay * Math.pow(backoffMultiplier, attempt - 1)) as Long,
                maxDelay
            )

            // Check for Retry-After header hint in exception message
            if (e.message?.contains('429')) {
                echo "[retryHttp] Rate limited (429). Using extended backoff."
                delay = Math.max(delay, 30000L)
            }

            echo "[retryHttp] Retrying in ${delay}ms..."
            sleep(time: delay, unit: 'MILLISECONDS')
        }
    }

    error("[retryHttp] HTTP request failed after ${totalAttempts} attempts. Last error: ${lastException?.message}")
}
