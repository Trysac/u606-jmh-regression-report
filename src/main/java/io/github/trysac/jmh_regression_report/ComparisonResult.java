package io.github.trysac.jmh_regression_report;

import java.util.List;
import java.util.Map;

/**
 * Result of comparing a benchmark between two files.
 *
 * @param status comparison status
 * @param benchmark benchmark name
 * @param mode JMH benchmark mode
 * @param params benchmark parameters
 * @param baseRawData raw samples from the base file
 * @param currentRawData raw samples from the new file
 * @param pValue Welch's t-test p-value
 * @param relativeChange relative change in the worse direction
 * @param reason human-readable explanation
 */
public record ComparisonResult(
    ComparisonStatus status,
    String benchmark,
    String mode,
    Map<String, String> params,
    List<Double> baseRawData,
    List<Double> currentRawData,
    double pValue,
    double relativeChange,
    String reason) {

  /** Creates a defensive copy of params and raw data lists. */
  public ComparisonResult {
    params = Map.copyOf(params);
    baseRawData = List.copyOf(baseRawData);
    currentRawData = List.copyOf(currentRawData);
  }
}
