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

  /** Real JMH 1.37 output: {@code rawData} is one inner array per fork, one value per iteration. */
  @Test
  void flattensNestedRawDataPerFork() throws Exception {
    Path file = Path.of(getClass().getResource("/fixtures/jmh-real-nested.json").toURI());

    List<JmhResult> results = JmhReader.read(file);
    assertEquals(2, results.size());
    assertEquals("bench.Bench.mul", results.get(0).benchmark());
    assertTrue(results.get(0).params().isEmpty());
    assertEquals(
        List.of(1859994937.409735, 2019958518.9268298, 1952171482.733707, 1959323299.1857598),
        results.get(0).rawData());
    assertEquals("bench.Bench.add", results.get(1).benchmark());
    assertEquals(
        List.of(0.5802079257549101, 0.5109084223861872, 0.49041373174810404, 0.4860973903821855),
        results.get(1).rawData());
  }

  @Test
  void rejectsNonNumberInsideNestedRawData() throws IOException {
    Path file = tempDir.resolve("bad-nested-raw.json");
    Files.writeString(
        file,
        "[{\"benchmark\":\"x\",\"mode\":\"avgt\",\"params\":{},\"primaryMetric\":{\"rawData\":[[\"a\"]]}}]");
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
