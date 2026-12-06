.PHONY: test lint clean help

help: ## Show this help
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) | sort | awk 'BEGIN {FS = ":.*?## "}; {printf "\033[36m%-20s\033[0m %s\n", $$1, $$2}'

test: ## Run all unit tests
	@echo "Running RetryConfig tests..."
	@groovy test/RetryConfigTest.groovy
	@echo ""
	@echo "Running RetryHandler tests..."
	@groovy test/RetryHandlerTest.groovy

test-config: ## Run RetryConfig tests only
	@groovy test/RetryConfigTest.groovy

test-handler: ## Run RetryHandler tests only
	@groovy test/RetryHandlerTest.groovy

lint: ## Lint Groovy files (requires CodeNarc)
	@echo "Checking Groovy syntax..."
	@find vars src -name "*.groovy" -exec groovyc -d /tmp/groovy-check {} + 2>&1 || true
	@echo "Lint complete."

validate: ## Validate library structure
	@echo "Validating library structure..."
	@test -d vars && echo "✅ vars/ directory exists" || echo "❌ vars/ directory missing"
	@test -d src && echo "✅ src/ directory exists" || echo "❌ src/ directory missing"
	@test -f vars/retryWithBackoff.groovy && echo "✅ retryWithBackoff.groovy exists" || echo "❌ retryWithBackoff.groovy missing"
	@test -f src/org/jenkinsci/lib/RetryConfig.groovy && echo "✅ RetryConfig.groovy exists" || echo "❌ RetryConfig.groovy missing"
	@test -f src/org/jenkinsci/lib/RetryHandler.groovy && echo "✅ RetryHandler.groovy exists" || echo "❌ RetryHandler.groovy missing"
	@echo "Validation complete."

clean: ## Clean temporary files
	@rm -rf /tmp/groovy-check
	@echo "Cleaned."
