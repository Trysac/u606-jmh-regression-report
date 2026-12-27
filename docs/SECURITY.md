# Security notes

## Threat model

`io.github.trysac:jmh-regression-report` reads caller-supplied JMH JSON files and writes comparison results to standard output. It has no network access, authentication or persistence. The main risks are untrusted input, resource exhaustion and supply chain.

Defended:

- **Malformed JSON structure**: `JmhReader` validates that the root is an array and that each entry has textual `benchmark` and `mode`, an object `params` with textual values and an object `primaryMetric` with a numeric `rawData` array. Invalid structure throws `JmhFormatException` with the message `not a JMH result file`.
- **Unsafe deserialization**: the code parses with Jackson's tree model and does not use `ObjectInputStream` or deserialize attacker-selected classes.
- **Command execution**: the CLI does not start a shell or process; it reads the two paths given on the command line and writes to standard output.
- **Statistical edge cases**: samples with fewer than 2 observations are marked `INCONCLUSIVE`; a zero variance denominator is handled; p-values are clamped to [0, 1].
- **Supply chain**: Jackson Databind is the only external dependency allowed by the project specification; the statistics implementation is in the repository.

Not defended:

- **File and memory limits**: `JmhReader.read` calls `Files.readAllBytes` and the code enforces no limit on file size, number of benchmark entries, number of samples or number of parameters. A large input can consume memory and CPU.
- **Path control**: the CLI reads any path supplied by the caller and does not sandbox file access.
- **Numeric validation**: JSON numbers are converted to `double`; the code does not reject non-finite values or impose domain-specific bounds.
- **Secrets**: the code does not read or write secrets, but it also does not scan input or output files for secret material.
- **Authentication and authorization**: the CLI and library have no access-control model and must be run under the caller's OS permissions.

## Publishing

Releases are git tags; publishing to Maven Central needs a namespace account and a signing key, which are never stored in the repository.

To report a vulnerability, use the repository's private vulnerability reporting channel.
