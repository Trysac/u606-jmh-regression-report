# jmh-regression-report

Two benchmark runs always differ, and a plain percentage cannot tell noise from a regression. This tool reads the JSON files produced by JMH, compares the raw samples with Welch's t-test and reports a regression only when the change is both statistically significant and large enough.

## Features

- Reads JMH JSON result files containing `benchmark`, `mode`, `params` and `primaryMetric.rawData`.
- Pairs benchmarks by benchmark name, mode and parameters.
- Computes the two-tailed p-value of Welch's t-test from the raw samples.
- Marks a result as `REGRESSION` only when the p-value is below `alpha` and the relative change is at least `minChange`.
- For `thrpt`, lower values are worse; for `avgt`, `sample`, `ss` and any other mode, higher values are worse.
- Lists benchmarks found in only one file as `ADDED` or `REMOVED`; these are never marked as regressions.
- Returns `INCONCLUSIVE` with the reason `needs at least 2 samples` when either side has fewer than 2 raw samples.
- Produces text, Markdown or JSON output and uses exit codes for CI: 0 no regression, 1 regression, 2 error.
- Uses Jackson Databind as its only external runtime dependency.

## Installation

This project is not published to Maven Central. Install from the repository:

```bash
git clone https://github.com/Trysac/u606-jmh-regression-report.git
cd u606-jmh-regression-report
mvn package
```

The executable jar is created at `target/jmh-regression-report-0.1.0.jar`.

## Usage

### As a library

```java
import io.github.trysac.jmh_regression_report.*;
import java.nio.file.Path;

class Demo {
  public static void main(String[] a) throws Exception {
    var base = JmhReader.read(Path.of("base.json"));
    var results = new Comparison(0.05, 0.05).compare(base, JmhReader.read(Path.of("new.json")));
    for (var r : results) System.out.println(r);
  }
}
```

Public API summary:

- `JmhReader.read(Path)` returns `List<JmhResult>`. It throws `IOException` when the file cannot be read and `JmhFormatException` with the message `not a JMH result file` when the JSON is not a valid JMH result file. The root must be a JSON array, and each entry must have textual `benchmark` and `mode`, an object `params` with textual values, and an object `primaryMetric` with a numeric `rawData` array.
- `JmhResult(benchmark, mode, params, rawData)` stores the parsed benchmark configuration; it defensively copies `params` and `rawData`.
- `WelchTest.pValue(double[] sample1, double[] sample2)` returns the two-tailed p-value clamped to [0, 1]. It throws `IllegalArgumentException` when either sample has fewer than 2 observations. If the combined variance denominator is zero, it returns 1.0 when the means are equal and 0.0 otherwise.
- `Comparison(double alpha, double minChange)` compares two result lists with `compare(List<JmhResult>, List<JmhResult>)` and returns `List<ComparisonResult>`.
- `ComparisonResult` exposes `status`, `benchmark`, `mode`, `params`, `baseRawData`, `currentRawData`, `pValue`, `relativeChange` and `reason`.
- `ComparisonStatus` is one of `UNCHANGED`, `REGRESSION`, `ADDED`, `REMOVED`, `INCONCLUSIVE`.
- Relative change is computed in the worse direction. If the base mean is zero, the result is 0.0 when the current mean is also zero and positive infinity when the current mean is non-zero.

### As a command-line tool

```bash
java -jar target/jmh-regression-report-0.1.0.jar base.json new.json --format text
java -jar target/jmh-regression-report-0.1.0.jar base.json new.json --format markdown
java -jar target/jmh-regression-report-0.1.0.jar base.json new.json --format json
```

Options:

- `--format text|markdown|json` (default: `text`)
- `--alpha <value>` (significance level, default: `0.05`)
- `--min-change <value>` (minimum relative change, default: `0.05`)

Exit codes:

- `0`: no regressions
- `1`: at least one regression
- `2`: error reading files or invalid arguments

## How to verify

Run the test suite:

```bash
mvn test
```

The tests use fixtures from `src/test/resources/fixtures/`; `CliProcessTest` assembles a runnable jar from the compiled classes and runtime dependencies and launches it with `java -jar`.

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Security](docs/SECURITY.md)
- [Testing](docs/TESTING.md)
- [Project record](docs/PROJECT.md)
- [Stack](docs/STACK.md)
