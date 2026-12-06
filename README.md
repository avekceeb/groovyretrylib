# Jenkins Retry Library

A comprehensive Groovy shared library for Jenkins CI that provides flexible retry functionality for pipeline closures. Supports exponential backoff, jitter, conditional retries, notifications, and more.

## 📦 Library Structure

```
├── vars/                           # Pipeline global variables (entry points)
│   ├── retryWithBackoff.groovy     # Main retry with full configuration
│   ├── simpleRetry.groovy          # Quick retry with minimal config
│   ├── retryUntil.groovy           # Retry until condition is truthy
│   ├── retryWithCondition.groovy   # Retry based on exception predicate
│   ├── retryWithNotify.groovy      # Retry with success/failure notifications
│   └── retryHttp.groovy            # HTTP-specific retry logic
├── src/org/jenkinsci/lib/          # Core library classes
│   ├── RetryConfig.groovy          # Configuration model
│   ├── RetryHandler.groovy         # Core retry execution engine
│   └── RetryExhaustedException.groovy  # Custom exception
└── test/                           # Unit tests
    └── RetryConfigTest.groovy      # Tests for RetryConfig
```

## 🚀 Quick Start

### Add to your Jenkinsfile

```groovy
@Library('jenkins-retry-lib') _

pipeline {
    agent any
    stages {
        stage('Deploy') {
            steps {
                retryWithBackoff(maxRetries: 5) {
                    sh 'deploy.sh'
                }
            }
        }
    }
}
```

### Install as Shared Library

1. Go to **Jenkins → Manage Jenkins → Configure System → Global Pipeline Libraries**
2. Add a library with:
   - **Name:** `jenkins-retry-lib`
   - **Default version:** `main`
   - **Retrieval method:** Modern SCM → Git
   - **Project Repository:** Your repo URL

## 📖 API Reference

### `retryWithBackoff(config) { ... }`

The main entry point. Full-featured retry with exponential backoff.

```groovy
retryWithBackoff(
    maxRetries: 5,              // Number of retries (default: 3)
    initialDelay: 1000,         // Initial delay in ms (default: 1000)
    maxDelay: 60000,            // Max delay cap in ms (default: 60000)
    backoffMultiplier: 2.0,     // Exponential multiplier (default: 2.0)
    useExponentialBackoff: true, // Use exponential backoff (default: true)
    jitter: false,              // Add random jitter (default: false)
    retryOnExceptions: [],      // Only retry on these exceptions (default: all)
    failMessage: 'Custom fail', // Custom failure message
    successMessage: 'Done!',    // Custom success message
    onRetry: { attempt, ex, delay ->  // Callback before each retry
        echo "Retry ${attempt} after ${delay}ms"
    }
) {
    sh 'unreliable-command'
}
```

### `simpleRetry(maxRetries?) { ... }`

Minimal retry with fixed delay.

```groovy
simpleRetry(5) {
    sh 'make test'
}
```

### `retryUntil(config) { ... }`

Retries until the closure returns a truthy value.

```groovy
retryUntil(maxRetries: 10, initialDelay: 5000) {
    def status = sh(script: 'check-health.sh', returnStdout: true).trim()
    return status == 'healthy'
}
```

### `retryWithCondition(config) { ... }`

Retry based on a custom predicate applied to exceptions.

```groovy
retryWithCondition(
    maxRetries: 5,
    condition: { e -> e.message?.contains('timeout') }
) {
    sh 'curl --connect-timeout 5 https://api.example.com'
}
```

### `retryWithNotify(config) { ... }`

Retry with notification callbacks.

```groovy
retryWithNotify(
    maxRetries: 3,
    onFailure: { msg -> slackSend(channel: '#ops', color: 'danger', message: msg) },
    onSuccess: { msg -> slackSend(channel: '#ops', color: 'good', message: msg) }
) {
    sh 'deploy.sh'
}
```

### `retryHttp(config) { ... }`

HTTP-aware retry with status code handling.

```groovy
retryHttp(maxRetries: 5, retryStatusCodes: [502, 503, 504]) {
    httpRequest url: 'https://api.example.com/deploy'
}
```

## 🔧 Backoff Strategies

### Exponential Backoff (default)

```
Attempt 1: fails → wait 1s
Attempt 2: fails → wait 2s
Attempt 3: fails → wait 4s
Attempt 4: fails → wait 8s
Attempt 5: fails → wait 16s
```

### Fixed Delay

```groovy
retryWithBackoff(
    maxRetries: 5,
    useExponentialBackoff: false,
    initialDelay: 5000
) { ... }
// Always waits 5s between attempts
```

### Exponential with Jitter

```groovy
retryWithBackoff(
    maxRetries: 5,
    jitter: true  // Adds ±25% randomization
) { ... }
// Prevents thundering herd in distributed systems
```

## 🏗️ Real-World Examples

### Docker Push with Retry

```groovy
@Library('jenkins-retry-lib') _

pipeline {
    agent any
    stages {
        stage('Push Image') {
            steps {
                retryWithBackoff(
                    maxRetries: 3,
                    initialDelay: 5000,
                    onRetry: { attempt, ex, delay ->
                        echo "Docker push failed (attempt ${attempt}): ${ex.message}"
                    }
                ) {
                    sh "docker push ${env.DOCKER_IMAGE}:${env.BUILD_NUMBER}"
                }
            }
        }
    }
}
```

### Kubernetes Deployment Verification

```groovy
@Library('jenkins-retry-lib') _

pipeline {
    agent any
    stages {
        stage('Verify Deployment') {
            steps {
                retryUntil(maxRetries: 30, initialDelay: 10000) {
                    def ready = sh(
                        script: '''
                            kubectl get deployment my-app -o jsonpath='{.status.readyReplicas}'
                        ''',
                        returnStdout: true
                    ).trim()
                    echo "Ready replicas: ${ready}"
                    return ready == '3'
                }
            }
        }
    }
}
```

### NPM Install with Network Retry

```groovy
@Library('jenkins-retry-lib') _

pipeline {
    agent any
    stages {
        stage('Install Dependencies') {
            steps {
                retryWithCondition(
                    maxRetries: 5,
                    initialDelay: 3000,
                    condition: { e ->
                        e.message?.contains('ETIMEDOUT') ||
                        e.message?.contains('ECONNRESET') ||
                        e.message?.contains('network')
                    }
                ) {
                    sh 'npm ci'
                }
            }
        }
    }
}
```

### API Health Check Before Deploy

```groovy
@Library('jenkins-retry-lib') _

pipeline {
    agent any
    stages {
        stage('Wait for API') {
            steps {
                retryHttp(maxRetries: 10, initialDelay: 5000) {
                    httpRequest(
                        url: "${env.API_URL}/health",
                        validResponseCodes: '200',
                        timeout: 10
                    )
                }
            }
        }
        stage('Deploy') {
            steps {
                sh 'deploy.sh'
            }
        }
    }
}
```

### Full Pipeline with Notifications

```groovy
@Library('jenkins-retry-lib') _

pipeline {
    agent any
    stages {
        stage('Deploy to Production') {
            steps {
                retryWithNotify(
                    maxRetries: 3,
                    initialDelay: 10000,
                    onFailure: { msg ->
                        slackSend(
                            channel: '#deployments',
                            color: 'danger',
                            message: "❌ Deployment FAILED:\n${msg}"
                        )
                    },
                    onSuccess: { msg ->
                        slackSend(
                            channel: '#deployments',
                            color: 'good',
                            message: "✅ Deployment succeeded: ${msg}"
                        )
                    }
                ) {
                    sh './deploy-production.sh'
                }
            }
        }
    }
}
```

## 🧪 Testing

Run the unit tests:

```bash
# If you have Groovy installed
groovy test/RetryConfigTest.groovy

# Or with the Jenkins test harness
mvn test
```

## 📋 Delay Calculation

The library calculates delays as follows:

```
Fixed delay:
    delay = initialDelay

Exponential backoff:
    delay = initialDelay × (backoffMultiplier ^ (attempt - 1))

With max cap:
    delay = min(calculated_delay, maxDelay)

With jitter (±25%):
    delay = calculated_delay + random(-25%, +25%)
```

Example with `initialDelay=1000`, `backoffMultiplier=2.0`, `maxDelay=30000`:

| Attempt | Base Delay | Capped | With Jitter Range |
|---------|-----------|--------|-------------------|
| 1 | 1,000ms | 1,000ms | 750–1,250ms |
| 2 | 2,000ms | 2,000ms | 1,500–2,500ms |
| 3 | 4,000ms | 4,000ms | 3,000–5,000ms |
| 4 | 8,000ms | 8,000ms | 6,000–10,000ms |
| 5 | 16,000ms | 16,000ms | 12,000–20,000ms |
| 6 | 32,000ms | 30,000ms | 22,500–37,500ms |

## 📄 License

MIT License - feel free to use in your Jenkins pipelines.
