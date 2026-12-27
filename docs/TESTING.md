# Testing

## Running

```sh
mvn test
```

## Policy

The tests use JUnit 5 assertions and temporary directories. They use no network and no remote service. Each test checks observable behavior: returned statuses, output text, exit codes, thrown exceptions and exception messages.

## Tiers

All tests run in the local JUnit 5 suite. No CI-only tag or external-tool tier is present in the code. `CliProcessTest` builds a runnable jar from the compiled classes and their runtime dependencies and starts it as a separate `java -jar` process.

## Layout

Tests live in `src/test/java/io/github/trysac/jmh_regression_report/`:

- `JmhReaderTest`: valid files, non-array roots, missing fields, non-object elements, wrong raw-data types and non-textual parameter values.
- `WelchTestTest`: reference p-value, large samples with a tiny difference, rejection of samples smaller than 2 and identical samples.
- `ComparisonTest`: pairing by name, mode and parameters; higher-is-worse and lower-is-worse regressions; thresholds; insufficient samples; equal files; zero variance; zero base mean; and override of alpha and min-change.
- `CliTest`: in-process CLI output formats, regressions, added and removed benchmarks, inconclusive results, threshold options, unreadable or invalid files and usage errors.
- `CliProcessTest`: packaged jar process on fixture files, checking regression, added/removed, equal and invalid inputs.

Fixture files are in `src/test/resources/fixtures/`: `base1.json`, `new1.json`, `base_add_remove.json`, `new_add_remove.json`, `equal.json` and `invalid.json`.
