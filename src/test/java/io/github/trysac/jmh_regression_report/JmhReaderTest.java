package io.github.trysac.jmh_regression_report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JmhReaderTest {

  @TempDir Path tempDir;

  /** Reads the JMH {@code primaryMetric.rawData} array from each benchmark entry. */
  @Test
  void readsValidFile() throws IOException {
    Path file = tempDir.resolve("valid.json");
    Files.writeString(
        file,
        "[{\"benchmark\":\"com.example.MyBenchmark.test\",\"mode\":\"avgt\","
            + "\"params\":{\"param1\":\"value1\"},\"primaryMetric\":{\"rawData\":[1.0,2.0,3.0]}},"
            + "{\"benchmark\":\"com.example.MyBenchmark.test2\",\"mode\":\"thrpt\","
            + "\"params\":{},\"primaryMetric\":{\"rawData\":[10.0,20.0]}}]");

    List<JmhResult> results = JmhReader.read(file);
    assertEquals(2, results.size());
    JmhResult first = results.get(0);
    assertEquals("com.example.MyBenchmark.test", first.benchmark());
    assertEquals("avgt", first.mode());
    assertEquals(1, first.params().size());
    assertEquals("value1", first.params().get("param1"));
    assertEquals(List.of(1.0, 2.0, 3.0), first.rawData());
    JmhResult second = results.get(1);
    assertTrue(second.params().isEmpty());
    assertEquals(List.of(10.0, 20.0), second.rawData());
  }

  @Test
  void rejectsNonArrayRoot() throws IOException {
    Path file = tempDir.resolve("non-array.json");
    Files.writeString(file, "{\"benchmark\":\"x\"}");
    JmhFormatException ex = assertThrows(JmhFormatException.class, () -> JmhReader.read(file));
    assertEquals("not a JMH result file", ex.getMessage());
  }

  @Test
  void rejectsMissingFields() throws IOException {
    Path file = tempDir.resolve("missing.json");
    Files.writeString(file, "[{\"mode\":\"avgt\"}]");
    JmhFormatException ex = assertThrows(JmhFormatException.class, () -> JmhReader.read(file));
    assertEquals("not a JMH result file", ex.getMessage());
  }

  @Test
  void rejectsNonObjectElement() throws IOException {
    Path file = tempDir.resolve("non-object.json");
    Files.writeString(file, "[1,2,3]");
    JmhFormatException ex = assertThrows(JmhFormatException.class, () -> JmhReader.read(file));
    assertEquals("not a JMH result file", ex.getMessage());
  }

  @Test
  void rejectsWrongRawDataType() throws IOException {
    Path file = tempDir.resolve("bad-raw.json");
    Files.writeString(
        file,
        "[{\"benchmark\":\"x\",\"mode\":\"avgt\",\"params\":{},\"primaryMetric\":{\"rawData\":[\"a\"]}}]");
    JmhFormatException ex = assertThrows(JmhFormatException.class, () -> JmhReader.read(file));
    assertEquals("not a JMH result file", ex.getMessage());
  }

  @Test
  void rejectsNonTextualParamValue() throws IOException {
    Path file = tempDir.resolve("bad-param.json");
    Files.writeString(
        file,
        "[{\"benchmark\":\"x\",\"mode\":\"avgt\",\"params\":{\"p\":1},\"primaryMetric\":{\"rawData\":[1.0,2.0]}}]");
    JmhFormatException ex = assertThrows(JmhFormatException.class, () -> JmhReader.read(file));
    assertEquals("not a JMH result file", ex.getMessage());
  }
}
