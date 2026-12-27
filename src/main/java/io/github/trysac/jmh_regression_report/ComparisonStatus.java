package io.github.trysac.jmh_regression_report;

/** Status of a comparison between two benchmark results. */
public enum ComparisonStatus {
  /** No significant regression between the two results. */
  UNCHANGED,
  /** A statistically significant regression was detected. */
  REGRESSION,
  /** The benchmark exists only in the new file. */
  ADDED,
  /** The benchmark exists only in the base file. */
  REMOVED,
  /** The comparison cannot be decided, for example with too few samples. */
  INCONCLUSIVE
}
