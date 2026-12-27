package io.github.trysac.jmh_regression_report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ComparisonTest {

  private static JmhResult result(
      String benchmark, String mode, Map<String, String> params, double... rawData) {
    return new JmhResult(benchmark, mode, params, toDoubleList(rawData));
  }

  private static List<Double> toDoubleList(double[] array) {
    List<Double> list = new java.util.ArrayList<>();
    for (double x : array) {
      list.add(x);
    }
    return list;
  }

  @Test
  void pairsByNameModeParams() {
    JmhResult base1 = result("bench1", "avgt", Map.of(), 1.0, 2.0, 3.0);
    JmhResult base2 = result("bench2", "avgt", Map.of("p", "1"), 10.0, 20.0);
    JmhResult curr1 = result("bench1", "avgt", Map.of(), 2.0, 3.0, 4.0);
    JmhResult curr2 = result("bench2", "avgt", Map.of("p", "2"), 20.0, 30.0);

    Comparison comparison = new Comparison(0.05, 0.05);
    List<ComparisonResult> results =
        comparison.compare(List.of(base1, base2), List.of(curr1, curr2));
    assertEquals(3, results.size());
    assertTrue(
        results.stream()
            .anyMatch(
                r -> r.status() == ComparisonStatus.UNCHANGED && r.benchmark().equals("bench1")));
    assertTrue(
        results.stream()
            .anyMatch(
                r ->
                    r.status() == ComparisonStatus.REMOVED
                        && r.benchmark().equals("bench2")
                        && r.params().containsKey("p")));
    assertTrue(
        results.stream()
            .anyMatch(
                r ->
                    r.status() == ComparisonStatus.ADDED
                        && r.benchmark().equals("bench2")
                        && r.params().get("p").equals("2")));
    assertTrue(results.stream().noneMatch(r -> r.status() == ComparisonStatus.REGRESSION));
  }

  @Test
  void regressionForHigherIsWorse() {
    JmhResult base = result("bench", "avgt", Map.of(), 1.0, 1.1, 1.2);
    JmhResult current = result("bench", "avgt", Map.of(), 1.5, 1.6, 1.7);
    Comparison comparison = new Comparison(0.05, 0.05);
    List<ComparisonResult> results = comparison.compare(List.of(base), List.of(current));
    assertEquals(1, results.size());
    ComparisonResult result = results.get(0);
    assertEquals(ComparisonStatus.REGRESSION, result.status());
    assertTrue(result.pValue() < 0.05);
    assertTrue(result.relativeChange() >= 0.05);
  }

  @Test
  void regressionForLowerIsWorse() {
    JmhResult base = result("bench", "thrpt", Map.of(), 100.0, 110.0, 120.0);
    JmhResult current = result("bench", "thrpt", Map.of(), 80.0, 85.0, 90.0);
    Comparison comparison = new Comparison(0.05, 0.05);
    List<ComparisonResult> results = comparison.compare(List.of(base), List.of(current));
    assertEquals(1, results.size());
    ComparisonResult result = results.get(0);
    assertEquals(ComparisonStatus.REGRESSION, result.status());
    assertTrue(result.pValue() < 0.05);
    assertTrue(result.relativeChange() >= 0.05);
  }

  @Test
  void noRegressionWhenChangeBelowThreshold() {
    JmhResult base = result("bench", "avgt", Map.of(), 1.0, 1.1, 1.2);
    JmhResult current = result("bench", "avgt", Map.of(), 1.03, 1.05, 1.07);
    Comparison comparison = new Comparison(0.05, 0.05);
    List<ComparisonResult> results = comparison.compare(List.of(base), List.of(current));
    assertEquals(1, results.size());
    assertEquals(ComparisonStatus.UNCHANGED, results.get(0).status());
  }

  @Test
  void noRegressionWhenPValueNotSignificant() {
    JmhResult base = result("bench", "avgt", Map.of(), 1.0, 2.0, 3.0, 4.0, 5.0);
    JmhResult current = result("bench", "avgt", Map.of(), 2.0, 3.0, 4.0, 5.0, 6.0);
    Comparison comparison = new Comparison(0.05, 0.05);
    List<ComparisonResult> results = comparison.compare(List.of(base), List.of(current));
    assertEquals(1, results.size());
    assertEquals(ComparisonStatus.UNCHANGED, results.get(0).status());
  }

  @Test
  void inconclusiveWhenFewSamples() {
    JmhResult base = result("bench", "avgt", Map.of(), 1.0);
    JmhResult current = result("bench", "avgt", Map.of(), 1.1, 1.2);
    Comparison comparison = new Comparison(0.05, 0.05);
    List<ComparisonResult> results = comparison.compare(List.of(base), List.of(current));
    assertEquals(1, results.size());
    ComparisonResult result = results.get(0);
    assertEquals(ComparisonStatus.INCONCLUSIVE, result.status());
    assertEquals("needs at least 2 samples", result.reason());
  }

  @Test
  void equalFilesGiveAllUnchanged() {
    JmhResult r1 = result("bench", "avgt", Map.of("p", "1"), 1.0, 2.0, 3.0);
    JmhResult r2 = result("bench2", "thrpt", Map.of(), 10.0, 20.0);
    List<JmhResult> results = List.of(r1, r2);
    Comparison comparison = new Comparison(0.05, 0.05);
    List<ComparisonResult> comparisonResults = comparison.compare(results, results);
    assertEquals(2, comparisonResults.size());
    comparisonResults.forEach(r -> assertEquals(ComparisonStatus.UNCHANGED, r.status()));
  }

  @Test
  void zeroVarianceHandled() {
    JmhResult base = result("bench", "avgt", Map.of(), 1.0, 1.0);
    JmhResult current = result("bench", "avgt", Map.of(), 1.0, 1.0);
    Comparison comparison = new Comparison(0.05, 0.05);
    List<ComparisonResult> results = comparison.compare(List.of(base), List.of(current));
    assertEquals(1, results.size());
    assertEquals(ComparisonStatus.UNCHANGED, results.get(0).status());
  }

  @Test
  void zeroBaseMeanWithZeroCurrentStaysUnchanged() {
    JmhResult base = result("bench", "avgt", Map.of(), 0.0, 0.0);
    JmhResult current = result("bench", "avgt", Map.of(), 0.0, 0.0);
    Comparison comparison = new Comparison(0.05, 0.05);
    List<ComparisonResult> results = comparison.compare(List.of(base), List.of(current));
    assertEquals(1, results.size());
    ComparisonResult comparisonResult = results.get(0);
    assertEquals(ComparisonStatus.UNCHANGED, comparisonResult.status());
    assertEquals(0.0, comparisonResult.relativeChange());
  }

  @Test
  void zeroBaseMeanWithNonZeroCurrentIsRegression() {
    JmhResult base = result("bench", "avgt", Map.of(), 0.0, 0.0);
    JmhResult current = result("bench", "avgt", Map.of(), 1.0, 1.0);
    Comparison comparison = new Comparison(0.05, 0.05);
    List<ComparisonResult> results = comparison.compare(List.of(base), List.of(current));
    assertEquals(1, results.size());
    ComparisonResult comparisonResult = results.get(0);
    assertEquals(ComparisonStatus.REGRESSION, comparisonResult.status());
    assertEquals(0.0, comparisonResult.pValue());
    assertTrue(Double.isInfinite(comparisonResult.relativeChange()));
  }

  @Test
  void alphaAndMinChangeOverride() {
    JmhResult base = result("bench", "avgt", Map.of(), 1.4, 1.5, 1.6, 1.7, 1.8);
    JmhResult current = result("bench", "avgt", Map.of(), 1.7, 1.8, 1.9, 2.0, 2.1);
    // With default thresholds this is a regression (p about 0.017, change about 18.75%)
    Comparison defaultComparison = new Comparison(0.05, 0.05);
    assertTrue(
        defaultComparison.compare(List.of(base), List.of(current)).get(0).status()
            == ComparisonStatus.REGRESSION);
    // With alpha=0.01 it is not significant enough
    Comparison strictComparison = new Comparison(0.01, 0.05);
    assertEquals(
        ComparisonStatus.UNCHANGED,
        strictComparison.compare(List.of(base), List.of(current)).get(0).status());
    // With min-change=0.2 it is not large enough
    Comparison largeChangeComparison = new Comparison(0.05, 0.2);
    assertEquals(
        ComparisonStatus.UNCHANGED,
        largeChangeComparison.compare(List.of(base), List.of(current)).get(0).status());
  }
}
