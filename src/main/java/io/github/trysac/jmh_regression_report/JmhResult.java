package io.github.trysac.jmh_regression_report;

import java.util.List;
import java.util.Map;

/**
 * A single benchmark result from a JMH JSON file.
 *
 * @param benchmark benchmark name
 * @param mode JMH benchmark mode
 * @param params benchmark parameters
 * @param rawData raw samples from {@code primaryMetric.rawData}
 */
public record JmhResult(
    String benchmark, String mode, Map<String, String> params, List<Double> rawData) {
  /** Creates a defensive copy of params and rawData. */
  public JmhResult {
    params = Map.copyOf(params);
    rawData = List.copyOf(rawData);
  }
}
