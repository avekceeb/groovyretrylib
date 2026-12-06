#!/usr/bin/env groovy
// vars/retryWithBackoff.groovy
// Jenkins Shared Library - Retry with Backoff
//
// Usage in Jenkinsfile:
//   retryWithBackoff(maxRetries: 3) {
//       sh 'curl -f https://example.com/api'
//   }

import org.jenkinsci.lib.RetryConfig
import org.jenkinsci.lib.RetryHandler

def call(Map config = [:], Closure body) {
    def retryConfig = new RetryConfig(
        maxRetries:     config.get('maxRetries', 3) as Integer,
        initialDelay:   config.get('initialDelay', 1000) as Long,
        maxDelay:       config.get('maxDelay', 60000) as Long,
        backoffMultiplier: config.get('backoffMultiplier', 2.0) as Double,
        useExponentialBackoff: config.get('useExponentialBackoff', true) as Boolean,
        retryOnExceptions: config.get('retryOnExceptions', []) as List<Class>,
        failMessage:    config.get('failMessage', 'All retry attempts exhausted'),
        successMessage: config.get('successMessage', null) as String,
        onRetry:        config.get('onRetry', null) as Closure,
        jitter:         config.get('jitter', false) as Boolean
    )

    def handler = new RetryHandler(retryConfig, this)
    return handler.execute(body)
}
