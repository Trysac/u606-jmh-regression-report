package io.github.trysac.jmh_regression_report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WelchTestTest {

  @Test
  @DisplayName("Welch p value matches the reference")
  void pValueMatchesReference() {
    double p = WelchTest.pValue(new double[] {1, 2, 3, 4, 5}, new double[] {2, 3, 4, 5, 6});
    assertEquals(0.3466, p, 0.001);
  }

  @Test
  void largeSamplesWithTinyDifferenceConverge() {
    double[] sample1 = new double[500];
    double[] sample2 = new double[500];
    for (int i = 0; i < 500; i++) {
      sample1[i] = i % 2;
      sample2[i] = sample1[i] + 1.0e-4;
    }
    double p = WelchTest.pValue(sample1, sample2);
    // Reference two-tailed p-value for t about 0.00316 with df = 998.
    assertEquals(0.9975, p, 0.002);
    org.junit.jupiter.api.Assertions.assertTrue(p >= 0.0 && p <= 1.0);
  }

  @Test
  void rejectsSmallSample() {
    assertThrows(
        IllegalArgumentException.class,
        () -> WelchTest.pValue(new double[] {1}, new double[] {2, 3}));
    assertThrows(
        IllegalArgumentException.class,
        () -> WelchTest.pValue(new double[] {1, 2}, new double[] {3}));
  }

  @Test
  void identicalSamplesGivePValueOne() {
    double[] data = {1.0, 2.0, 3.0, 4.0, 5.0};
    double p = WelchTest.pValue(data, data.clone());
    assertEquals(1.0, p, 0.0001);
  }
}
