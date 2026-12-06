package org.jenkinsci.lib

/**
 * Integration-style tests for RetryHandler.
 * Uses a mock script context to simulate Jenkins pipeline environment.
 *
 * Run with: groovy test/RetryHandlerTest.groovy
 */

class MockScript implements Serializable {
    List<String> messages = []
    List<Long> sleepCalls = []
    boolean shouldFail = true
    int failCount = 0
    int currentAttempt = 0

    void echo(String msg) {
        messages << msg
        println "  [echo] ${msg}"
    }

    void sleep(Map params) {
        long duration = params.time as Long
        sleepCalls << duration
    }
}

class RetryHandlerTest {

    static int testsPassed = 0
    static int testsFailed = 0

    static void assertEqual(def expected, def actual, String testName) {
        if (expected == actual) {
            println "  ✅ PASS: ${testName}"
            testsPassed++
        } else {
            println "  ❌ FAIL: ${testName} - Expected: ${expected}, Got: ${actual}"
            testsFailed++
        }
    }

    static void assertTrue(boolean condition, String testName) {
        if (condition) {
            println "  ✅ PASS: ${testName}"
            testsPassed++
        } else {
            println "  ❌ FAIL: ${testName}"
            testsFailed++
        }
    }

    static void testSuccessfulFirstAttempt() {
        println "\n📋 Test: Successful First Attempt"
        def mockScript = new MockScript()
        def config = new RetryConfig(maxRetries: 3, initialDelay: 100L)
        def handler = new RetryHandler(config, mockScript)

        def result = handler.execute({ return "success" })

        assertEqual("success", result, "Returns closure result")
        assertEqual(0, mockScript.sleepCalls.size(), "No sleep calls on first-attempt success")
    }

    static void testRetryThenSuccess() {
        println "\n📋 Test: Retry Then Success"
        def mockScript = new MockScript()
        def config = new RetryConfig(
            maxRetries: 3,
            initialDelay: 100L,
            useExponentialBackoff: false
        )
        def handler = new RetryHandler(config, mockScript)

        int callCount = 0
        def result = handler.execute({
            callCount++
            if (callCount < 3) {
                throw new RuntimeException("Transient failure")
            }
            return "recovered"
        })

        assertEqual("recovered", result, "Returns result after recovery")
        assertEqual(3, callCount, "Closure called 3 times")
        assertEqual(2, mockScript.sleepCalls.size(), "Slept twice (between retries)")
    }

    static void testAllRetriesExhausted() {
        println "\n📋 Test: All Retries Exhausted"
        def mockScript = new MockScript()
        def config = new RetryConfig(
            maxRetries: 2,
            initialDelay: 100L,
            useExponentialBackoff: false
        )
        def handler = new RetryHandler(config, mockScript)

        boolean exceptionThrown = false
        try {
            handler.execute({
                throw new RuntimeException("Always fails")
            })
        } catch (RetryExhaustedException e) {
            exceptionThrown = true
            assertTrue(e.message.contains("Always fails"), "Exception contains original error")
            assertTrue(e.cause instanceof RuntimeException, "Cause is the original exception")
        }

        assertTrue(exceptionThrown, "RetryExhaustedException thrown")
    }

    static void testNonRetryableException() {
        println "\n📋 Test: Non-Retryable Exception"
        def mockScript = new MockScript()
        def config = new RetryConfig(
            maxRetries: 5,
            initialDelay: 100L,
            retryOnExceptions: [IOException]
        )
        def handler = new RetryHandler(config, mockScript)

        boolean exceptionThrown = false
        int callCount = 0
        try {
            handler.execute({
                callCount++
                throw new IllegalArgumentException("Not retryable")
            })
        } catch (IllegalArgumentException e) {
            exceptionThrown = true
        }

        assertTrue(exceptionThrown, "Original exception thrown (not RetryExhausted)")
        assertEqual(1, callCount, "Closure called only once (no retries)")
    }

    static void testExponentialBackoffDelays() {
        println "\n📋 Test: Exponential Backoff Delays"
        def mockScript = new MockScript()
        def config = new RetryConfig(
            maxRetries: 4,
            initialDelay: 1000L,
            backoffMultiplier: 2.0d,
            maxDelay: 60000L,
            useExponentialBackoff: true
        )
        def handler = new RetryHandler(config, mockScript)

        try {
            handler.execute({
                throw new RuntimeException("fail")
            })
        } catch (RetryExhaustedException e) {
            // Expected
        }

        assertEqual(1000L, mockScript.sleepCalls[0], "First delay: 1000ms")
        assertEqual(2000L, mockScript.sleepCalls[1], "Second delay: 2000ms")
        assertEqual(4000L, mockScript.sleepCalls[2], "Third delay: 4000ms")
        assertEqual(8000L, mockScript.sleepCalls[3], "Fourth delay: 8000ms")
    }

    static void testOnRetryCallback() {
        println "\n📋 Test: onRetry Callback"
        def mockScript = new MockScript()
        def callbackAttempts = []
        def callbackExceptions = []

        def config = new RetryConfig(
            maxRetries: 3,
            initialDelay: 100L,
            useExponentialBackoff: false,
            onRetry: { attempt, exception, delay ->
                callbackAttempts << attempt
                callbackExceptions << exception.message
            }
        )
        def handler = new RetryHandler(config, mockScript)

        int callCount = 0
        try {
            handler.execute({
                callCount++
                throw new RuntimeException("Error #${callCount}")
            })
        } catch (RetryExhaustedException e) {
            // Expected
        }

        assertEqual(3, callbackAttempts.size(), "Callback invoked 3 times")
        assertEqual(1, callbackAttempts[0], "First callback: attempt 1")
        assertEqual(2, callbackAttempts[1], "Second callback: attempt 2")
        assertEqual(3, callbackAttempts[2], "Third callback: attempt 3")
    }

    static void main(String[] args) {
        println "=" * 60
        println "🧪 Jenkins Retry Library - Handler Tests"
        println "=" * 60

        testSuccessfulFirstAttempt()
        testRetryThenSuccess()
        testAllRetriesExhausted()
        testNonRetryableException()
        testExponentialBackoffDelays()
        testOnRetryCallback()

        println "\n" + "=" * 60
        println "📊 Results: ${testsPassed} passed, ${testsFailed} failed"
        println "=" * 60

        if (testsFailed > 0) {
            System.exit(1)
        }
    }
}

// Run tests
RetryHandlerTest.main(args)
