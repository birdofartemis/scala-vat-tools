# scala-vat-tools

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

You need a JDK and [sbt](https://www.scala-sbt.org/download/).

```shell
sbt compile
sbt test
sbt scalafmtCheckAll scalafmtSbtCheck   # check formatting
sbt scalafmtAll scalafmtSbt             # fix formatting
```

## License

[Apache License 2.0](LICENSE)
