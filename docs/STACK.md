# Stack

## Used

| Tool | Why |
|---|---|
| Java 21 (LTS) | The code uses records, switch expressions and collection factory methods; the specification requires Java >= 21. |
| Maven | The documented build and test commands are `mvn package` and `mvn test`; packaging produces an executable jar. |
| Jackson Databind | Used by `JmhReader` to parse JMH JSON and by `Cli` to write JSON output. It is the only allowed dependency (`>=2.20,<3`). |
| JUnit 5 | The tests use JUnit Jupiter assertions, `@Test`, `@BeforeAll` and `@TempDir`. |

## Discarded

| Tool | Why not |
|---|---|
| jqwik | No property-based tests are present in the repository; the suite is example-based JUnit 5. |
| JaCoCo | No coverage report or coverage gate is present in the source tree. |
| Checkstyle / SpotBugs | Not referenced by the source or tests in this repository. |
| Shell scripts for gates | No shell script is used by the source or tests. |
