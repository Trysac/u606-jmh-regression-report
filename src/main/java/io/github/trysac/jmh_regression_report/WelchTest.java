package io.github.trysac.jmh_regression_report;

/**
 * Implements Welch's t-test for equality of means of two samples with possibly unequal variances.
 */
public final class WelchTest {

  private WelchTest() {}

  /**
   * Computes the two-tailed p-value for Welch's t-test.
   *
   * @param sample1 first sample
   * @param sample2 second sample
   * @return p-value between 0 and 1
   * @throws IllegalArgumentException if either sample has fewer than 2 observations
   */
  public static double pValue(double[] sample1, double[] sample2) {
    if (sample1.length < 2 || sample2.length < 2) {
      throw new IllegalArgumentException("each sample must have at least 2 observations");
    }
    double mean1 = mean(sample1);
    double mean2 = mean(sample2);
    double var1 = variance(sample1, mean1);
    double var2 = variance(sample2, mean2);
    int n1 = sample1.length;
    int n2 = sample2.length;
    double denominator = var1 / n1 + var2 / n2;
    if (denominator == 0.0) {
      return mean1 == mean2 ? 1.0 : 0.0;
    }
    double t = (mean1 - mean2) / Math.sqrt(denominator);
    double df =
        Math.pow(denominator, 2)
            / (Math.pow(var1, 2) / (n1 * n1 * (n1 - 1)) + Math.pow(var2, 2) / (n2 * n2 * (n2 - 1)));
    double p = 2.0 * (1.0 - tCdf(Math.abs(t), df));
    if (Double.isNaN(p)) {
      return Double.NaN;
    }
    return Math.max(0.0, Math.min(1.0, p));
  }

  private static double mean(double[] data) {
    double sum = 0.0;
    for (double x : data) {
      sum += x;
    }
    return sum / data.length;
  }

  private static double variance(double[] data, double mean) {
    double sum = 0.0;
    for (double x : data) {
      double diff = x - mean;
      sum += diff * diff;
    }
    return sum / (data.length - 1);
  }

  private static double tCdf(double t, double df) {
    if (t < 0) {
      return 1 - tCdf(-t, df);
    }
    double x = df / (df + t * t);
    double ib = regularizedBeta(x, df / 2, 0.5);
    return 1 - 0.5 * ib;
  }

  private static double regularizedBeta(double x, double a, double b) {
    if (x <= 0) {
      return 0.0;
    }
    if (x >= 1) {
      return 1.0;
    }
    double logBeta = logGamma(a) + logGamma(b) - logGamma(a + b);
    double front = Math.exp(Math.log(x) * a + Math.log(1 - x) * b - logBeta);
    // Numerical Recipes symmetry branch: evaluate the continued fraction on the side that
    // converges quickly. For the t distribution x = df / (df + t^2) is close to 1 for small |t|,
    // so the direct fraction would need O(df) iterations and never reach the tolerance.
    if (x < (a + 1.0) / (a + b + 2.0)) {
      return front * betaCf(x, a, b) / a;
    }
    return 1.0 - front * betaCf(1.0 - x, b, a) / b;
  }

  private static double betaCf(double x, double a, double b) {
    // With the symmetry branch above the fraction converges in a few tens of iterations even for
    // large degrees of freedom; 10000 leaves ample headroom before giving up on convergence.
    int maxIterations = 10000;
    double epsilon = 3.0e-7;
    double fpMin = 1.0e-30;
    double qab = a + b;
    double qap = a + 1.0;
    double qam = a - 1.0;
    double c = 1.0;
    double d = 1.0 - qab * x / qap;
    if (Math.abs(d) < fpMin) {
      d = fpMin;
    }
    d = 1.0 / d;
    double h = d;
    for (int m = 1; m <= maxIterations; m++) {
      int m2 = 2 * m;
      double aa = m * (b - m) * x / ((qam + m2) * (a + m2));
      d = 1.0 + aa * d;
      if (Math.abs(d) < fpMin) {
        d = fpMin;
      }
      c = 1.0 + aa / c;
      if (Math.abs(c) < fpMin) {
        c = fpMin;
      }
      d = 1.0 / d;
      h *= d * c;
      aa = -(a + m) * (qab + m) * x / ((a + m2) * (qap + m2));
      d = 1.0 + aa * d;
      if (Math.abs(d) < fpMin) {
        d = fpMin;
      }
      c = 1.0 + aa / c;
      if (Math.abs(c) < fpMin) {
        c = fpMin;
      }
      d = 1.0 / d;
      double del = d * c;
      h *= del;
      if (Math.abs(del - 1.0) < epsilon) {
        break;
      }
    }
    return h;
  }

  private static double logGamma(double x) {
    double[] cof = {
      76.18009172947146,
      -86.50532032941678,
      24.01409824083091,
      -1.231739572450155,
      0.1208650973866179e-2,
      -0.5395239384953e-5
    };
    double y = x;
    double tmp = x + 5.5;
    tmp -= (x + 0.5) * Math.log(tmp);
    double ser = 1.000000000190015;
    for (int j = 0; j < cof.length; j++) {
      y += 1.0;
      ser += cof[j] / y;
    }
    return -tmp + Math.log(2.5066282746310007 * ser / x);
  }
}
