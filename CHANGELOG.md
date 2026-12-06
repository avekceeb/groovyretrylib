# Jenkins Retry Library - Changelog

## [1.0.0] - 2024-01-01

### Added
- `retryWithBackoff` - Main retry function with full configuration
- `simpleRetry` - Minimal retry with fixed delay
- `retryUntil` - Retry until condition is truthy
- `retryWithCondition` - Retry based on exception predicate
- `retryWithNotify` - Retry with success/failure callbacks
- `retryHttp` - HTTP-specific retry logic
- `RetryConfig` - Configuration model class
- `RetryHandler` - Core retry execution engine
- `RetryExhaustedException` - Custom exception for exhausted retries
- Exponential backoff support
- Fixed delay support
- Random jitter to prevent thundering herd
- Exception filtering (retry on specific exception types)
- Custom onRetry callbacks
- Comprehensive logging
- Unit tests for RetryConfig and RetryHandler
- Example Jenkinsfiles (declarative and scripted)
- Full API documentation
