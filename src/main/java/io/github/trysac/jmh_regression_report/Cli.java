package io.github.trysac.jmh_regression_report;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Command-line interface for comparing JMH result files. */
public final class Cli {

  private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

  private Cli() {}

  /**
   * Main entry point.
   *
   * @param args command-line arguments
   */
  public static void main(String[] args) {
    int exitCode = run(args);
    System.exit(exitCode);
  }

  /**
   * Runs the CLI logic and returns the exit code.
   *
   * @param args command-line arguments
   * @return exit code: 0 no regressions, 1 regressions found, 2 error
   */
  static int run(String[] args) {
    if (args.length < 2) {
      System.err.println(
          "Usage: java -jar jmh-regression-report.jar base.json new.json [--format text|markdown|json] [--alpha 0.05] [--min-change 0.05]");
      return 2;
    }

    Path basePath = Path.of(args[0]);
    Path newPath = Path.of(args[1]);
    String format = "text";
    double alpha = 0.05;
    double minChange = 0.05;

    for (int i = 2; i < args.length; i++) {
      String arg = args[i];
      switch (arg) {
        case "--format":
          if (i + 1 >= args.length) {
            System.err.println("Missing value for --format");
            return 2;
          }
          format = args[++i];
          if (!format.equals("text") && !format.equals("markdown") && !format.equals("json")) {
            System.err.println("Invalid format: " + format);
            return 2;
          }
          break;
        case "--alpha":
          if (i + 1 >= args.length) {
            System.err.println("Missing value for --alpha");
            return 2;
          }
          try {
            alpha = Double.parseDouble(args[++i]);
          } catch (NumberFormatException e) {
            System.err.println("Invalid alpha: " + args[i]);
            return 2;
          }
          break;
        case "--min-change":
          if (i + 1 >= args.length) {
            System.err.println("Missing value for --min-change");
            return 2;
          }
          try {
            minChange = Double.parseDouble(args[++i]);
          } catch (NumberFormatException e) {
            System.err.println("Invalid min-change: " + args[i]);
            return 2;
          }
          break;
        default:
          System.err.println("Unknown option: " + arg);
          return 2;
      }
    }

    try {
      List<JmhResult> baseResults = JmhReader.read(basePath);
      List<JmhResult> newResults = JmhReader.read(newPath);
      Comparison comparison = new Comparison(alpha, minChange);
      List<ComparisonResult> results = comparison.compare(baseResults, newResults);
      output(results, format);
      return results.stream().anyMatch(r -> r.status() == ComparisonStatus.REGRESSION) ? 1 : 0;
    } catch (IOException | JmhFormatException e) {
      System.err.println("Error reading files: " + e.getMessage());
      return 2;
    }
  }

  private static void output(List<ComparisonResult> results, String format) throws IOException {
    switch (format) {
      case "text":
        for (ComparisonResult result : results) {
          System.out.println(formatText(result));
        }
        break;
      case "markdown":
        System.out.println(
            "| Status | Benchmark | Mode | Params | p-value | Relative change | Reason |");
        System.out.println(
            "|--------|-----------|------|--------|---------|-----------------|--------|");
        for (ComparisonResult result : results) {
          System.out.println(formatMarkdown(result));
        }
        break;
      case "json":
        JSON_MAPPER.enable(SerializationFeature.INDENT_OUTPUT);
        JSON_MAPPER.writeValue(System.out, results);
        break;
      default:
        throw new IllegalArgumentException("Unsupported format: " + format);
    }
  }

  private static String formatText(ComparisonResult result) {
    StringBuilder sb = new StringBuilder();
    sb.append(result.status()).append(": ");
    sb.append("benchmark=").append(result.benchmark());
    sb.append(" mode=").append(result.mode());
    sb.append(" params=").append(result.params());
    if (!Double.isNaN(result.pValue())) {
      sb.append(" p-value=").append(result.pValue());
      sb.append(" relative-change=").append(result.relativeChange());
    }
    if (result.reason() != null && !result.reason().isEmpty()) {
      sb.append(" reason=").append(result.reason());
    }
    return sb.toString();
  }

  private static String formatMarkdown(ComparisonResult result) {
    return String.format(
        "| %s | %s | %s | %s | %s | %s | %s |",
        result.status(),
        result.benchmark(),
        result.mode(),
        result.params(),
        Double.isNaN(result.pValue()) ? "" : String.valueOf(result.pValue()),
        Double.isNaN(result.relativeChange()) ? "" : String.valueOf(result.relativeChange()),
        result.reason() == null ? "" : result.reason());
  }
}
