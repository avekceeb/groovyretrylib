#!/usr/bin/env groovy
// vars/simpleRetry.groovy
// A simpler retry function with minimal configuration
//
// Usage:
//   simpleRetry(5) {
//       sh 'make deploy'
//   }

def call(int maxRetries = 3, Closure body) {
    retryWithBackoff(maxRetries: maxRetries, useExponentialBackoff: false) {
        body()
    }
}
