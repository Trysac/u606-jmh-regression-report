package io.github.trysac.jmh_regression_report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CliTest {

  private static final String DOCUMENTED_COMMAND =
      "jmh-regression-report base.json new.json --format text|markdown|json";

  @TempDir Path tempDir;

  @Test
  void supportsDocumentedCommandForm() throws IOException {
    assertTrue(DOCUMENTED_COMMAND.contains("--format"));
    Path base = writeJson("base.json", benchmark("bench", "avgt", "{}", "[1.0,2.0,3.0]"));
    Path newFile = writeJson("new.json", benchmark("bench", "avgt", "{}", "[1.0,2.0,3.0]"));

    for (String format : new String[] {"text", "markdown", "json"}) {
      RunResult result = runCli(base.toString(), newFile.toString(), "--format", format);
      assertEquals(0, result.exitCode);
      assertFalse(result.stdout.isBlank());
      switch (format) {
        case "text":
          assertTrue(result.stdout.contains("UNCHANGED"));
          break;
        case "markdown":
          assertTrue(result.stdout.contains("| Status |"));
          assertTrue(result.stdout.contains("UNCHANGED"));
          break;
        default:
          assertTrue(result.stdout.contains("\"status\""));
          assertTrue(result.stdout.contains("UNCHANGED"));
          break;
      }
    }
  }

  @Test
  void reportsRegressionAcrossFormats() throws IOException {
    Path base = writeJson("base-reg.json", benchmark("bench", "avgt", "{}", "[1.0,1.1,1.2]"));
    Path newFile = writeJson("new-reg.json", benchmark("bench", "avgt", "{}", "[2.0,2.1,2.2]"));

    for (String format : new String[] {"text", "markdown", "json"}) {
      RunResult result = runCli(base.toString(), newFile.toString(), "--format", format);
      assertEquals(1, result.exitCode);
      assertTrue(result.stdout.contains("REGRESSION"));
    }

    RunResult text = runCli(base.toString(), newFile.toString(), "--format", "text");
    assertTrue(text.stdout.contains("p-value="));
    assertTrue(text.stdout.contains("relative-change="));
    assertTrue(text.stdout.contains("reason=significant regression"));
  }

  @Test
  void reportsAddedAndRemovedBenchmarks() throws IOException {
    String removed = entry("bench2", "avgt", "{}", "[4.0,5.0,6.0]");
    String added = entry("bench3", "avgt", "{}", "[7.0,8.0,9.0]");
    String shared = entry("bench1", "avgt", "{}", "[1.0,2.0,3.0]");
    Path base = writeJson("base-ar.json", "[" + shared + "," + removed + "]");
    Path newFile = writeJson("new-ar.json", "[" + shared + "," + added + "]");

    RunResult text = runCli(base.toString(), newFile.toString(), "--format", "text");
    assertEquals(0, text.exitCode);
    assertTrue(text.stdout.contains("ADDED"));
    assertTrue(text.stdout.contains("REMOVED"));
    assertTrue(text.stdout.contains("reason=not present in base file"));
    assertTrue(text.stdout.contains("reason=not present in new file"));

    RunResult markdown = runCli(base.toString(), newFile.toString(), "--format", "markdown");
    assertEquals(0, markdown.exitCode);
    assertTrue(markdown.stdout.contains("ADDED"));
    assertTrue(markdown.stdout.contains("REMOVED"));
    assertTrue(markdown.stdout.contains("not present in base file"));
    assertTrue(markdown.stdout.contains("not present in new file"));

    RunResult json = runCli(base.toString(), newFile.toString(), "--format", "json");
    assertEquals(0, json.exitCode);
    assertTrue(json.stdout.contains("\"status\""));
    assertTrue(json.stdout.contains("ADDED"));
    assertTrue(json.stdout.contains("REMOVED"));
  }

  @Test
  void reportsInconclusiveWhenTooFewSamples() throws IOException {
    Path base = writeJson("base-inc.json", benchmark("bench", "avgt", "{}", "[1.0]"));
    Path newFile = writeJson("new-inc.json", benchmark("bench", "avgt", "{}", "[1.1,1.2]"));

    RunResult text = runCli(base.toString(), newFile.toString(), "--format", "text");
    assertEquals(0, text.exitCode);
    assertTrue(text.stdout.contains("INCONCLUSIVE"));
    assertTrue(text.stdout.contains("reason=needs at least 2 samples"));

    RunResult markdown = runCli(base.toString(), newFile.toString(), "--format", "markdown");
    assertEquals(0, markdown.exitCode);
    assertTrue(markdown.stdout.contains("INCONCLUSIVE"));
    assertTrue(markdown.stdout.contains("needs at least 2 samples"));

    RunResult json = runCli(base.toString(), newFile.toString(), "--format", "json");
    assertEquals(0, json.exitCode);
    assertTrue(json.stdout.contains("INCONCLUSIVE"));
  }

  @Test
  void honorsAlphaAndMinChangeOptionsInProcess() throws IOException {
    Path base =
        writeJson("base-th.json", benchmark("bench", "avgt", "{}", "[1.4,1.5,1.6,1.7,1.8]"));
    Path newFile =
        writeJson("new-th.json", benchmark("bench", "avgt", "{}", "[1.7,1.8,1.9,2.0,2.1]"));

    assertEquals(1, runCli(base.toString(), newFile.toString(), "--format", "text").exitCode);
    assertEquals(0, runCli(base.toString(), newFile.toString(), "--alpha", "0.01").exitCode);
    assertEquals(0, runCli(base.toString(), newFile.toString(), "--min-change", "0.2").exitCode);
  }

  @Test
  void exitsTwoOnUnreadableOrInvalidFiles() throws IOException {
    Path invalid = writeJson("invalid.json", "not json");
    Path valid = writeJson("valid.json", benchmark("bench", "avgt", "{}", "[1.0,2.0]"));

    RunResult invalidResult = runCli(invalid.toString(), valid.toString(), "--format", "text");
    assertEquals(2, invalidResult.exitCode);
    assertTrue(invalidResult.stderr.contains("Error reading files"));

    Path notJmh = writeJson("not-jmh.json", "{\"hello\":\"world\"}");
    RunResult notJmhResult = runCli(notJmh.toString(), valid.toString(), "--format", "text");
    assertEquals(2, notJmhResult.exitCode);
    assertTrue(notJmhResult.stderr.contains("Error reading files"));
    assertTrue(notJmhResult.stderr.contains("not a JMH result file"));

    Path missing = tempDir.resolve("does-not-exist.json");
    RunResult missingResult = runCli(missing.toString(), valid.toString(), "--format", "text");
    assertEquals(2, missingResult.exitCode);
    assertTrue(missingResult.stderr.contains("Error reading files"));
  }

  @Test
  void exitsTwoOnUsageErrors() {
    assertEquals(2, runCli().exitCode);
    assertEquals(2, runCli("only-one.json").exitCode);

    RunResult missingFormat = runCli("base.json", "new.json", "--format");
    assertEquals(2, missingFormat.exitCode);
    assertTrue(missingFormat.stderr.contains("Missing value for --format"));

    RunResult badFormat = runCli("base.json", "new.json", "--format", "xml");
    assertEquals(2, badFormat.exitCode);
    assertTrue(badFormat.stderr.contains("Invalid format: xml"));

    RunResult missingAlpha = runCli("base.json", "new.json", "--alpha");
    assertEquals(2, missingAlpha.exitCode);
    assertTrue(missingAlpha.stderr.contains("Missing value for --alpha"));

    RunResult badAlpha = runCli("base.json", "new.json", "--alpha", "oops");
    assertEquals(2, badAlpha.exitCode);
    assertTrue(badAlpha.stderr.contains("Invalid alpha: oops"));

    RunResult missingMinChange = runCli("base.json", "new.json", "--min-change");
    assertEquals(2, missingMinChange.exitCode);
    assertTrue(missingMinChange.stderr.contains("Missing value for --min-change"));

    RunResult badMinChange = runCli("base.json", "new.json", "--min-change", "oops");
    assertEquals(2, badMinChange.exitCode);
    assertTrue(badMinChange.stderr.contains("Invalid min-change: oops"));

    RunResult unknown = runCli("base.json", "new.json", "--bogus");
    assertEquals(2, unknown.exitCode);
    assertTrue(unknown.stderr.contains("Unknown option: --bogus"));
  }

  private static String entry(String name, String mode, String params, String rawData) {
    return "{\"benchmark\":\""
        + name
        + "\",\"mode\":\""
        + mode
        + "\",\"params\":"
        + params
        + ",\"primaryMetric\":{\"rawData\":"
        + rawData
        + "}}";
  }

  private static String benchmark(String name, String mode, String params, String rawData) {
    return "[" + entry(name, mode, params, rawData) + "]";
  }

  private Path writeJson(String name, String content) throws IOException {
    Path file = tempDir.resolve(name);
    Files.writeString(
        file, content, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    return file;
  }

  private static RunResult runCli(String... args) {
    ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
    ByteArrayOutputStream errBytes = new ByteArrayOutputStream();
    PrintStream originalOut = System.out;
    PrintStream originalErr = System.err;
    try (PrintStream out = new PrintStream(outBytes, true, StandardCharsets.UTF_8);
        PrintStream err = new PrintStream(errBytes, true, StandardCharsets.UTF_8)) {
      System.setOut(out);
      System.setErr(err);
      int exitCode = Cli.run(args);
      out.flush();
      err.flush();
      return new RunResult(
          exitCode,
          outBytes.toString(StandardCharsets.UTF_8),
          errBytes.toString(StandardCharsets.UTF_8));
    } finally {
      System.setOut(originalOut);
      System.setErr(originalErr);
    }
  }

  private record RunResult(int exitCode, String stdout, String stderr) {}
}
