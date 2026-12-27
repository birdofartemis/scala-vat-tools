# scala-vat-tools

[![CI](https://github.com/birdofartemis/scala-vat-tools/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/birdofartemis/scala-vat-tools/actions/workflows/ci.yml)

A lightweight Scala library and toolkit to validate VAT numbers and to generate
valid ones for tests. The goal is to support every country, one at a time, and
to offer the same features to other languages through a Docker image and SDKs.

**Status:** early development. No country is supported yet. See the
[open issues](https://github.com/birdofartemis/scala-vat-tools/issues) for what
comes next.

## Project layout

| Path | Contents |
| --- | --- |
| `specs/` | One YAML file per country with its VAT number rules |
| `docs/countries/` | The official documentation behind each country's rules |
| `modules/core/` | Validation and generation, with no runtime dependencies |
| `modules/server/` | HTTP API on top of `core` |

Code lives in the package `io.github.birdofartemis.vat`.

## Build and test

You need JDK 25 and [sbt](https://www.scala-sbt.org/download/). The project uses
Scala 3.9 LTS and sbt 2, and the sbt launcher downloads the right versions of
both.

```shell
sbt compile
sbt test          # only runs tests affected by your changes
sbt testFull      # runs every test
sbt "scalafmtCheckAll; scalafmtSbtCheck"   # check formatting
sbt "scalafmtAll; scalafmtSbt"             # fix formatting
```

## Compatibility

The `core` library works on Java 17 or later, in Scala 3.9 or later projects.
Scala 2.13 projects can't use it.

## Contributing

Changes go through a pull request, and the checks must pass before it can be
merged. Name branches `type/short-description`, for example
`feature/portuguese-vat` or `refactor/checksum`.

## License

[Apache License 2.0](LICENSE)
