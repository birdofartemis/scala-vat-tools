# scala-vat-tools

[![CI](https://github.com/birdofartemis/scala-vat-tools/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/birdofartemis/scala-vat-tools/actions/workflows/ci.yml)

A lightweight Scala library and toolkit to validate VAT numbers and to generate
valid ones for tests. The goal is to support every country, one at a time, and
to offer the same features to other languages through a Docker image and SDKs.

**Status:** early development, not released yet. See the
[open issues](https://github.com/birdofartemis/scala-vat-tools/issues) for what
comes next.

## Supported countries

| Country | Check digit | Holder types |
| --- | --- | --- |
| [Portugal](docs/countries/PT.md) | Yes | Person, sole trader, legal entity, public body, other |

When a number doesn't show who holds it, or no official source explains it, the
holder type is `Unknown`.

## Project layout

| Path | Contents |
| --- | --- |
| `specs/` | One YAML file per country with its VAT number rules |
| `docs/countries/` | The official documentation behind each country's rules |
| `modules/core/` | Validation and generation, with no runtime dependencies |
| `modules/spec-compiler/` | Turns the YAML files into Scala code during the build |
| `modules/server/` | HTTP API on top of `core` |

Code lives in the package `io.github.birdofartemis.vat`.

## Usage

```scala
import io.github.birdofartemis.vat.core.*

VatNumbers.validate("PT 299 999 998")                 // country from the prefix
VatNumbers.validate(CountryCode("PT"), "299999998")   // country given

VatNumbers.generate(CountryCode("PT"))                              // random
VatNumbers.generate(CountryCode("PT"), HolderType.LegalEntity)      // for a company or association
VatNumbers.generate(CountryCode("PT"), HolderType.LegalEntity, 42)  // repeatable
```

`validate` returns either the reason why the number is wrong, or a `VatNumber`
with the type of holder and how much the check proves:

- `Checksum`: the format and the check digit are right.
- `Format`: only the format is right, because the country publishes no check
  digit calculation.

A valid number follows the country's rules, but it may not have been issued to
anyone.

**Generated numbers are for tests.** They are random, so one could match the
number of a real person or company.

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
