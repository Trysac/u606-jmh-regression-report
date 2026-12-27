package io.github.trysac.jmh_regression_report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.HashSet;
import java.util.Set;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Launches a packaged jar as a separate process with {@code java -jar} on the fixture files.
 *
 * <p>The build of the repository has no jar packaging step before the test phase, so the test
 * assembles a runnable jar from the compiled classes and their runtime dependencies.
 */
class CliProcessTest {

  private static final Path FIXTURES = Path.of("src", "test", "resources", "fixtures");

  @TempDir static Path tempDir;

  private static Path jar;

  @BeforeAll
  static void buildExecutableJar() throws IOException {
    jar = tempDir.resolve("jmh-regression-report.jar");
    Manifest manifest = new Manifest();
    manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
    manifest.getMainAttributes().put(Attributes.Name.MAIN_CLASS, Cli.class.getName());
    Set<String> written = new HashSet<>();
    try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar), manifest)) {
      addLocation(out, locationOf(Cli.class), written);
      addLocation(out, locationOf(ObjectMapper.class), written);
      addLocation(out, locationOf(JsonFactory.class), written);
      addLocation(out, locationOf(JsonProperty.class), written);
    }
  }

  @Test
  void reportsRegressionFromFixtureFiles() throws Exception {
    ProcessResult result = runJar(fixture("base1.json"), fixture("new1.json"), "--format", "text");
    assertEquals(1, result.exitCode);
    assertTrue(result.stdout.contains("REGRESSION"));
  }

  @Test
  void exitsZeroForAddedAndRemovedFixtures() throws Exception {
    ProcessResult result =
        runJar(fixture("base_add_remove.json"), fixture("new_add_remove.json"), "--format", "text");
    assertEquals(0, result.exitCode);
    assertTrue(result.stdout.contains("ADDED"));
    assertTrue(result.stdout.contains("REMOVED"));
  }

  @Test
  void exitsZeroForEqualFixtures() throws Exception {
    ProcessResult result = runJar(fixture("equal.json"), fixture("equal.json"), "--format", "text");
    assertEquals(0, result.exitCode);
    assertTrue(result.stdout.contains("UNCHANGED"));
  }

  @Test
  void exitsTwoOnInvalidFixture() throws Exception {
    ProcessResult result =
        runJar(fixture("invalid.json"), fixture("equal.json"), "--format", "text");
    assertEquals(2, result.exitCode);
    assertTrue(result.stderr.contains("Error reading files"));
  }

  private static Path locationOf(Class<?> type) {
    CodeSource source = type.getProtectionDomain().getCodeSource();
    if (source == null) {
      throw new IllegalStateException("no code source for " + type.getName());
    }
    try {
      return Path.of(source.getLocation().toURI());
    } catch (URISyntaxException e) {
      throw new IllegalStateException(e);
    }
  }

  private static void addLocation(JarOutputStream out, Path location, Set<String> written)
      throws IOException {
    if (Files.isDirectory(location)) {
      addDirectory(out, location, written);
    } else {
      addArchive(out, location, written);
    }
  }

  private static void addDirectory(JarOutputStream out, Path dir, Set<String> written)
      throws IOException {
    try (Stream<Path> walk = Files.walk(dir)) {
      for (Path file : walk.filter(Files::isRegularFile).sorted().toList()) {
        String name = dir.relativize(file).toString().replace(File.separatorChar, '/');
        if (written.add(name)) {
          out.putNextEntry(new JarEntry(name));
          Files.copy(file, out);
          out.closeEntry();
        }
      }
    }
  }

  private static void addArchive(JarOutputStream out, Path archive, Set<String> written)
      throws IOException {
    try (JarFile jarFile = new JarFile(archive.toFile())) {
      for (JarEntry entry : jarFile.stream().toList()) {
        String name = entry.getName();
        if (entry.isDirectory()
            || name.equals("META-INF/MANIFEST.MF")
            || name.equals("module-info.class")
            || name.startsWith("META-INF/versions/")
            || name.endsWith(".SF")
            || name.endsWith(".DSA")
            || name.endsWith(".RSA")
            || !written.add(name)) {
          continue;
        }
        out.putNextEntry(new JarEntry(name));
        try (InputStream in = jarFile.getInputStream(entry)) {
          in.transferTo(out);
        }
        out.closeEntry();
      }
    }
  }

  private static String fixture(String name) {
    return FIXTURES.resolve(name).toString();
  }

  private static ProcessResult runJar(String... args) throws Exception {
    String javaHome = System.getProperty("java.home");
    String javaBin = javaHome + File.separator + "bin" + File.separator + "java";
    String[] command = new String[args.length + 3];
    command[0] = javaBin;
    command[1] = "-jar";
    command[2] = jar.toString();
    System.arraycopy(args, 0, command, 3, args.length);
    Process process = new ProcessBuilder(command).start();
    String stdout = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    String stderr = new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
    int exitCode = process.waitFor();
    return new ProcessResult(exitCode, stdout, stderr);
  }

  private record ProcessResult(int exitCode, String stdout, String stderr) {}
}
