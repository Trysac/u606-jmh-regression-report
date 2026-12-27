# Architecture

This document describes the design of the JMH regression report library.

## Overview

The library provides these components:

- `JmhReader`: parses JMH JSON result files into a list of `JmhResult` records.
- `JmhResult`: record holding benchmark name, mode, parameter map and raw samples from `primaryMetric.rawData`.
- `WelchTest`: computes the two-tailed p-value of Welch's t-test for two samples, including the t-distribution CDF through the regularized incomplete beta function.
- `Comparison`: compares two lists of `JmhResult` and produces `ComparisonResult` records with statuses `UNCHANGED`, `REGRESSION`, `ADDED`, `REMOVED` or `INCONCLUSIVE`.
- `ComparisonResult`: record containing the paired data, p-value, relative change and reason.
- `Cli`: command-line interface that reads two files, calls `Comparison` and prints text, Markdown or JSON output.

`JmhFormatException` is thrown by `JmhReader` when a file is not a valid JMH result file; its message is fixed to `not a JMH result file`.

## Design decisions

- **JSON parsing**: `JmhReader` uses Jackson Databind to read a tree. The root must be an array; each element must be an object with textual `benchmark` and `mode`, an object `params` whose values are textual, and an object `primaryMetric` with an array of numeric `rawData`.
- **Statistical test**: Welch's t-test is implemented in `WelchTest` without an external statistics dependency. It rejects samples with fewer than 2 observations, handles a zero variance denominator, clamps p-values to [0, 1] and evaluates the incomplete beta fraction with a maximum of 10000 iterations and epsilon 3e-7.
- **Comparison thresholds**: a result is `REGRESSION` only when `pValue < alpha` and `relativeChange >= minChange`.
- **Direction of change**: for `thrpt`, lower is worse. For every other mode, higher is worse.
- **Sample size**: paired comparisons with fewer than 2 samples on either side are `INCONCLUSIVE` with reason `needs at least 2 samples`.
- **Pairing**: benchmarks are matched by benchmark name, mode and parameters; parameter maps are converted to sorted `key=value` text for the key. Benchmarks present in only one file are `ADDED` or `REMOVED`.
- **Zero base mean**: relative change is 0.0 when both means are zero and positive infinity when the base mean is zero and the current mean is not.
- **Defensive copies**: `JmhResult` and `ComparisonResult` copy parameter maps and raw data lists.

## Command-line tool

The CLI accepts two file paths, an output format and optional thresholds. It calls `JmhReader.read` for both files, calls `Comparison.compare`, prints results in `text`, `markdown` or `json` format and returns an exit code: 0 for no regressions, 1 when any result has status `REGRESSION`, and 2 for usage errors or file-reading errors.

## Future enhancements

No HTML output, charts, trend analysis or CI plugin integration is implemented in the current code.
