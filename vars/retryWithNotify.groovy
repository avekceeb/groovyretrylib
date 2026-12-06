#!/usr/bin/env groovy
// vars/retryWithNotify.groovy
// Retries a closure and sends notifications (e.g., Slack) on final failure
//
// Usage:
//   retryWithNotify(
//       maxRetries: 3,
//       channel: '#deployments',
//       onFailure: { msg -> slackSend(color: 'danger', message: msg) }
//   ) {
//       sh 'deploy.sh'
//   }

def call(Map config = [:], Closure body) {
    def maxRetries = config.get('maxRetries', 3) as Integer
    def initialDelay = config.get('initialDelay', 2000) as Long
    def backoffMultiplier = config.get('backoffMultiplier', 2.0) as Double
    def maxDelay = config.get('maxDelay', 60000) as Long
    def onFailure = config.get('onFailure', null) as Closure
    def onSuccess = config.get('onSuccess', null) as Closure

    int totalAttempts = maxRetries + 1
    Exception lastException = null
    def result = null
    boolean succeeded = false

    for (int attempt = 1; attempt <= totalAttempts; attempt++) {
        try {
            echo "[retryWithNotify] Attempt ${attempt}/${totalAttempts}..."
            result = body()
            succeeded = true
            break
        } catch (Exception e) {
            lastException = e
            echo "[retryWithNotify] Attempt ${attempt}/${totalAttempts} failed: ${e.message}"

            if (attempt >= totalAttempts) {
                break
            }

            long delay = Math.min(
                (initialDelay * Math.pow(backoffMultiplier, attempt - 1)) as Long,
                maxDelay
            )
            echo "[retryWithNotify] Waiting ${delay}ms..."
            sleep(time: delay, unit: 'MILLISECONDS')
        }
    }

    if (succeeded) {
        echo "[retryWithNotify] Operation succeeded"
        if (onSuccess != null) {
            onSuccess("Operation succeeded${lastException != null ? ' after retries' : ''}")
        }
    } else {
        def errorMsg = "[retryWithNotify] FAILED after ${totalAttempts} attempts. Last error: ${lastException?.message}"
        echo errorMsg
        if (onFailure != null) {
            onFailure(errorMsg)
        }
        throw lastException ?: new RuntimeException(errorMsg)
    }

    return result
}
