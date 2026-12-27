# Project record

## Objective

Compares two JMH result files and marks real regressions with a significance test, a minimum change and an exit code for CI.

## Scope

- In scope: reading JMH JSON files with `benchmark`, `mode`, `params` and `primaryMetric.rawData`; pairing benchmark configurations by name, mode and parameters; computing Welch's t-test p-values; classifying results as `UNCHANGED`, `REGRESSION`, `ADDED`, `REMOVED` or `INCONCLUSIVE`; configurable `alpha` and `minChange`; and a CLI with text, Markdown and JSON output and exit codes 0, 1 and 2.
- Out of scope: running benchmarks, charts and a history of results.

## Timeline

| Date | Event                                                 |
| ---- | ----------------------------------------------------- |
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric                  | Value               |
| ----------------------- | ------------------- |
| Tokens (input / output) | 2474486 / 130892    |
| Hours (human)           | pending measurement |
| Cost (USD)              | 0.1834              |
