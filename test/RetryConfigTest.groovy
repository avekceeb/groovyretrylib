package org.jenkinsci.lib

/**
 * Unit tests for RetryConfig.
 * Run with: groovy test/RetryConfigTest.groovy
 */

class RetryConfigTest {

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

    static void testDefaultConfig() {
        println "\n📋 Test: Default Configuration"
        def config = new RetryConfig()

        assertEqual(3, config.maxRetries, "Default maxRetries is 3")
        assertEqual(1000L, config.initialDelay, "Default initialDelay is 1000")
        assertEqual(60000L, config.maxDelay, "Default maxDelay is 60000")
        assertEqual(2.0d, config.backoffMultiplier, "Default backoffMultiplier is 2.0")
        assertEqual(true, config.useExponentialBackoff, "Default exponential backoff is true")
        assertEqual(false, config.jitter, "Default jitter is false")
        assertEqual(true, config.retryOnExceptions.isEmpty(), "Default retryOnExceptions is empty")
    }

    static void testFixedDelayCalculation() {
        println "\n📋 Test: Fixed Delay Calculation"
        def config = new RetryConfig(
            useExponentialBackoff: false,
            initialDelay: 5000L
        )

        assertEqual(5000L, config.calculateDelay(1), "Fixed delay attempt 1")
        assertEqual(5000L, config.calculateDelay(2), "Fixed delay attempt 2")
        assertEqual(5000L, config.calculateDelay(3), "Fixed delay attempt 3")
        assertEqual(5000L, config.calculateDelay(10), "Fixed delay attempt 10")
    }

    static void testExponentialBackoffCalculation() {
        println "\n📋 Test: Exponential Backoff Calculation"
        def config = new RetryConfig(
            useExponentialBackoff: true,
            initialDelay: 1000L,
            backoffMultiplier: 2.0d,
            maxDelay: 60000L
        )

        assertEqual(1000L, config.calculateDelay(1), "Exponential attempt 1: 1000ms")
        assertEqual(2000L, config.calculateDelay(2), "Exponential attempt 2: 2000ms")
        assertEqual(4000L, config.calculateDelay(3), "Exponential attempt 3: 4000ms")
        assertEqual(8000L, config.calculateDelay(4), "Exponential attempt 4: 8000ms")
        assertEqual(16000L, config.calculateDelay(5), "Exponential attempt 5: 16000ms")
        assertEqual(32000L, config.calculateDelay(6), "Exponential attempt 6: 32000ms")
    }

    static void testMaxDelayCap() {
        println "\n📋 Test: Max Delay Cap"
        def config = new RetryConfig(
            useExponentialBackoff: true,
            initialDelay: 1000L,
            backoffMultiplier: 2.0d,
            maxDelay: 10000L
        )

        assertEqual(1000L, config.calculateDelay(1), "Under cap: 1000ms")
        assertEqual(2000L, config.calculateDelay(2), "Under cap: 2000ms")
        assertEqual(4000L, config.calculateDelay(3), "Under cap: 4000ms")
        assertEqual(8000L, config.calculateDelay(4), "Under cap: 8000ms")
        assertEqual(10000L, config.calculateDelay(5), "Capped at max: 10000ms")
        assertEqual(10000L, config.calculateDelay(10), "Still capped: 10000ms")
    }

    static void testJitterRange() {
        println "\n📋 Test: Jitter Range (±25%)"
        def config = new RetryConfig(
            useExponentialBackoff: false,
            initialDelay: 10000L,
            jitter: true
        )

        // Run multiple times to verify jitter stays within bounds
        boolean allInRange = true
        100.times {
            long delay = config.calculateDelay(1)
            if (delay < 7500L || delay > 12500L) {
                allInRange = false
            }
        }
        assertTrue(allInRange, "All jittered delays within ±25% range (7500-12500)")
    }

    static void testShouldRetryOnAllExceptions() {
        println "\n📋 Test: Retry on All Exceptions (empty list)"
        def config = new RetryConfig(retryOnExceptions: [])

        assertTrue(config.shouldRetryOn(new RuntimeException("test")), "Retries on RuntimeException")
        assertTrue(config.shouldRetryOn(new IOException("test")), "Retries on IOException")
        assertTrue(config.shouldRetryOn(new NullPointerException("test")), "Retries on NullPointerException")
    }

    static void testShouldRetryOnSpecificExceptions() {
        println "\n📋 Test: Retry on Specific Exceptions"
        def config = new RetryConfig(
            retryOnExceptions: [IOException, SocketTimeoutException]
        )

        assertTrue(config.shouldRetryOn(new IOException("test")), "Retries on IOException")
        assertTrue(config.shouldRetryOn(new SocketTimeoutException("test")), "Retries on SocketTimeoutException")
        assertTrue(!config.shouldRetryOn(new RuntimeException("test")), "Does NOT retry on RuntimeException")
        assertTrue(!config.shouldRetryOn(new NullPointerException("test")), "Does NOT retry on NullPointerException")
    }

    static void testToString() {
        println "\n📋 Test: toString()"
        def config = new RetryConfig(
            maxRetries: 5,
            initialDelay: 2000L,
            maxDelay: 30000L,
            backoffMultiplier: 3.0d,
            useExponentialBackoff: true,
            jitter: true
        )

        String str = config.toString()
        assertTrue(str.contains("maxRetries=5"), "toString contains maxRetries")
        assertTrue(str.contains("initialDelay=2000ms"), "toString contains initialDelay")
        assertTrue(str.contains("exponential=true"), "toString contains exponential flag")
        assertTrue(str.contains("jitter=true"), "toString contains jitter flag")
    }

    static void testCustomBackoffMultiplier() {
        println "\n📋 Test: Custom Backoff Multiplier (1.5x)"
        def config = new RetryConfig(
            useExponentialBackoff: true,
            initialDelay: 1000L,
            backoffMultiplier: 1.5d,
            maxDelay: 60000L
        )

        assertEqual(1000L, config.calculateDelay(1), "1.5x attempt 1: 1000ms")
        assertEqual(1500L, config.calculateDelay(2), "1.5x attempt 2: 1500ms")
        assertEqual(2250L, config.calculateDelay(3), "1.5x attempt 3: 2250ms")
        assertEqual(3375L, config.calculateDelay(4), "1.5x attempt 4: 3375ms")
    }

    static void main(String[] args) {
        println "=" * 60
        println "🧪 Jenkins Retry Library - Unit Tests"
        println "=" * 60

        testDefaultConfig()
        testFixedDelayCalculation()
        testExponentialBackoffCalculation()
        testMaxDelayCap()
        testJitterRange()
        testShouldRetryOnAllExceptions()
        testShouldRetryOnSpecificExceptions()
        testToString()
        testCustomBackoffMultiplier()

        println "\n" + "=" * 60
        println "📊 Results: ${testsPassed} passed, ${testsFailed} failed"
        println "=" * 60

        if (testsFailed > 0) {
            System.exit(1)
        }
    }
}

// Stub classes for testing outside Jenkins
class SocketTimeoutException extends IOException {
    SocketTimeoutException(String msg) { super(msg) }
}

// Run tests
RetryConfigTest.main(args)
