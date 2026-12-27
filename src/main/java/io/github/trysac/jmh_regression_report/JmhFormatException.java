package io.github.trysac.jmh_regression_report;

/** Thrown when a file is not a valid JMH result file. */
public final class JmhFormatException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  /** Machine-readable error code. */
  public static final String CODE = "JMH_FORMAT_ERROR";

  /**
   * Creates a new exception.
   *
   * @param message human-readable message
   */
  public JmhFormatException(String message) {
    super(message);
  }
}
