# Use Jackson for JSON parsing and implement Welch's t-test internally

Status: accepted (generated, pending human review)

## Context

The library needs to parse JMH JSON files and perform a statistical test. External dependencies beyond Jackson were not allowed, so the t-test had to be implemented from scratch.

## Decision

Use Jackson Databind for JSON parsing (allowed runtime dependency) and implement Welch's t-test, including the regularized incomplete beta function, internally.

## Consequences

Avoids adding a large statistics library, keeping the jar size small. The implementation is tested against known p-values. The code is self-contained and has no runtime dependencies besides Jackson.
