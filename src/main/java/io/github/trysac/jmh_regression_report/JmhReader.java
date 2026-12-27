package io.github.trysac.jmh_regression_report;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Reads JMH JSON result files. */
public final class JmhReader {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private JmhReader() {}

  /**
   * Reads JMH results from a JSON file.
   *
   * @param path the file to read
   * @return the list of benchmark results
   * @throws IOException if the file cannot be read
   * @throws JmhFormatException if the file does not contain valid JMH results
   */
  public static List<JmhResult> read(Path path) throws IOException {
    JsonNode root = MAPPER.readTree(Files.readAllBytes(path));
    if (!root.isArray()) {
      throw new JmhFormatException("not a JMH result file");
    }
    List<JmhResult> results = new ArrayList<>();
    for (JsonNode node : root) {
      results.add(parseResult(node));
    }
    return results;
  }

  private static JmhResult parseResult(JsonNode node) {
    if (!node.isObject()) {
      throw new JmhFormatException("not a JMH result file");
    }
    JsonNode benchmarkNode = node.get("benchmark");
    JsonNode modeNode = node.get("mode");
    JsonNode paramsNode = node.get("params");
    JsonNode primaryMetricNode = node.get("primaryMetric");
    if (benchmarkNode == null
        || !benchmarkNode.isTextual()
        || modeNode == null
        || !modeNode.isTextual()
        || (paramsNode != null && !paramsNode.isObject())
        || primaryMetricNode == null
        || !primaryMetricNode.isObject()) {
      throw new JmhFormatException("not a JMH result file");
    }
    JsonNode rawDataNode = primaryMetricNode.get("rawData");
    if (rawDataNode == null || !rawDataNode.isArray()) {
      throw new JmhFormatException("not a JMH result file");
    }
    String benchmark = benchmarkNode.asText();
    String mode = modeNode.asText();
    Map<String, String> params = parseParams(paramsNode);
    List<Double> rawData = parseRawData(rawDataNode);
    return new JmhResult(benchmark, mode, params, rawData);
  }

  private static Map<String, String> parseParams(JsonNode paramsNode) {
    Map<String, String> params = new HashMap<>();
    if (paramsNode == null) {
      return params;
    }
    for (Map.Entry<String, JsonNode> entry : paramsNode.properties()) {
      JsonNode valueNode = entry.getValue();
      if (!valueNode.isTextual()) {
        throw new JmhFormatException("not a JMH result file");
      }
      params.put(entry.getKey(), valueNode.asText());
    }
    return params;
  }

  private static List<Double> parseRawData(JsonNode rawDataNode) {
    List<Double> rawData = new ArrayList<>();
    for (JsonNode forkNode : rawDataNode) {
      if (forkNode.isArray()) {
        for (JsonNode valueNode : forkNode) {
          rawData.add(numberValue(valueNode));
        }
      } else {
        rawData.add(numberValue(forkNode));
      }
    }
    return rawData;
  }

  private static double numberValue(JsonNode valueNode) {
    if (!valueNode.isNumber()) {
      throw new JmhFormatException("not a JMH result file");
    }
    return valueNode.asDouble();
  }
}
