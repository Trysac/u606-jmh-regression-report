package io.github.trysac.jmh_regression_report;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Compares two sets of JMH benchmark results and flags statistically significant regressions. */
public final class Comparison {

  private final double alpha;
  private final double minChange;

  /**
   * Creates a comparison with the given thresholds.
   *
   * @param alpha significance level for Welch's t-test (default 0.05)
   * @param minChange minimum relative change to consider a regression (default 0.05)
   */
  public Comparison(double alpha, double minChange) {
    this.alpha = alpha;
    this.minChange = minChange;
  }

  /**
   * Compares the base and current benchmark results.
   *
   * @param baseResults results from the baseline file
   * @param currentResults results from the new file
   * @return list of comparison results, one per unique benchmark configuration
   */
  public List<ComparisonResult> compare(
      List<JmhResult> baseResults, List<JmhResult> currentResults) {
    Map<String, JmhResult> baseMap = toKeyMap(baseResults);
    Map<String, JmhResult> currentMap = toKeyMap(currentResults);
    List<ComparisonResult> results = new ArrayList<>();

    // Benchmarks only in base (removed) or only in current (added)
    for (Map.Entry<String, JmhResult> entry : baseMap.entrySet()) {
      if (!currentMap.containsKey(entry.getKey())) {
        JmhResult base = entry.getValue();
        results.add(
            new ComparisonResult(
                ComparisonStatus.REMOVED,
                base.benchmark(),
                base.mode(),
                base.params(),
                base.rawData(),
                List.of(),
                Double.NaN,
                Double.NaN,
                "not present in new file"));
      }
    }
    for (Map.Entry<String, JmhResult> entry : currentMap.entrySet()) {
      if (!baseMap.containsKey(entry.getKey())) {
        JmhResult current = entry.getValue();
        results.add(
            new ComparisonResult(
                ComparisonStatus.ADDED,
                current.benchmark(),
                current.mode(),
                current.params(),
                List.of(),
                current.rawData(),
                Double.NaN,
                Double.NaN,
                "not present in base file"));
      }
    }

    // Paired benchmarks
    for (Map.Entry<String, JmhResult> entry : baseMap.entrySet()) {
      String key = entry.getKey();
      if (currentMap.containsKey(key)) {
        JmhResult base = entry.getValue();
        JmhResult current = currentMap.get(key);
        results.add(comparePair(base, current));
      }
    }
    return results;
  }

  private ComparisonResult comparePair(JmhResult base, JmhResult current) {
    // Check sample sizes
    if (base.rawData().size() < 2 || current.rawData().size() < 2) {
      return new ComparisonResult(
          ComparisonStatus.INCONCLUSIVE,
          base.benchmark(),
          base.mode(),
          base.params(),
          base.rawData(),
          current.rawData(),
          Double.NaN,
          Double.NaN,
          "needs at least 2 samples");
    }

    double pValue;
    try {
      pValue = WelchTest.pValue(toDoubleArray(base.rawData()), toDoubleArray(current.rawData()));
    } catch (IllegalArgumentException e) {
      // Should not happen because we checked sizes, but defensively
      return new ComparisonResult(
          ComparisonStatus.INCONCLUSIVE,
          base.benchmark(),
          base.mode(),
          base.params(),
          base.rawData(),
          current.rawData(),
          Double.NaN,
          Double.NaN,
          e.getMessage());
    }

    double baseMean = mean(base.rawData());
    double currentMean = mean(current.rawData());
    double relativeChange = computeRelativeChange(baseMean, currentMean, base.mode());

    boolean isRegression = pValue < alpha && relativeChange >= minChange;
    ComparisonStatus status =
        isRegression ? ComparisonStatus.REGRESSION : ComparisonStatus.UNCHANGED;
    return new ComparisonResult(
        status,
        base.benchmark(),
        base.mode(),
        base.params(),
        base.rawData(),
        current.rawData(),
        pValue,
        relativeChange,
        isRegression ? "significant regression" : "");
  }

  private double computeRelativeChange(double baseMean, double currentMean, String mode) {
    if (baseMean == 0.0) {
      return currentMean == 0.0 ? 0.0 : Double.POSITIVE_INFINITY;
    }
    boolean higherIsWorse = !mode.equals("thrpt");
    if (higherIsWorse) {
      return (currentMean - baseMean) / baseMean;
    } else {
      return (baseMean - currentMean) / baseMean;
    }
  }

  private static double mean(List<Double> data) {
    double sum = 0.0;
    for (double x : data) {
      sum += x;
    }
    return sum / data.size();
  }

  private static double[] toDoubleArray(List<Double> list) {
    double[] array = new double[list.size()];
    for (int i = 0; i < list.size(); i++) {
      array[i] = list.get(i);
    }
    return array;
  }

  private static Map<String, JmhResult> toKeyMap(List<JmhResult> results) {
    Map<String, JmhResult> map = new HashMap<>();
    for (JmhResult result : results) {
      map.put(key(result), result);
    }
    return map;
  }

  private static String key(JmhResult result) {
    String paramsStr =
        result.params().entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(e -> e.getKey() + "=" + e.getValue())
            .collect(Collectors.joining(",", "{", "}"));
    return result.benchmark() + "|" + result.mode() + "|" + paramsStr;
  }
}
