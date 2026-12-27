# scala-vat-tools

[![CI](https://github.com/birdofartemis/scala-vat-tools/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/birdofartemis/scala-vat-tools/actions/workflows/ci.yml)

A lightweight Scala library and toolkit to validate VAT numbers and to generate
valid ones for tests. The goal is to support every country, one at a time, and
to offer the same features to other languages through a Docker image and SDKs.

**Status:** early development. Before version 1.0, a new version may change how
things work. See the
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
| `openapi.yaml` | Description of the HTTP API, generated from its code |

Code lives in the package `io.github.birdofartemis.vat`.

## Use it from Scala

The library is not on Maven Central yet. Download the jar from the
[latest release](https://github.com/birdofartemis/scala-vat-tools/releases/latest)
and put it in the `lib/` folder of your sbt project.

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

## Use it over HTTP

The API gives the same features to any language. It runs inside your own
infrastructure and calls nobody else. The image is on
[Docker Hub](https://hub.docker.com/r/marcomedeiros/scala-vat-tools), for amd64
and arm64:

```shell
docker run --rm --publish 8080:8080 marcomedeiros/scala-vat-tools
```

This runs the latest version. In production, choose an exact one from the
[releases](https://github.com/birdofartemis/scala-vat-tools/releases), such as
`marcomedeiros/scala-vat-tools:0.1.0`.

| Request | Purpose |
| --- | --- |
| `GET /v1/validate/{number}` | Validate a number, with `?country=PT` if it has no prefix |
| `POST /v1/generate` | Generate numbers for tests |
| `GET /v1/countries` | Supported countries, with their holder types and sources |
| `GET /health` | Tells Docker or Kubernetes that the service is running |
| `GET /openapi.yaml` | [API description](openapi.yaml) |

```shell
$ curl localhost:8080/v1/validate/PT299999998
{"valid":true,"country":"PT","holderType":"person","confidence":"checksum","compact":"299999998","formatted":"PT299999998"}

$ curl localhost:8080/v1/validate/299999999?country=PT
{"valid":false,"country":"PT","reason":{"code":"wrong_check_digit","message":"The check digit is wrong"}}

$ curl localhost:8080/v1/generate --json '{"country": "PT", "holderType": "legal_entity", "count": 2, "seed": 42}'
{"seed":42,"numbers":[{"country":"PT","holderType":"legal_entity","confidence":"checksum","compact":"518402584","formatted":"PT518402584"},{"country":"PT","holderType":"legal_entity","confidence":"checksum","compact":"536437530","formatted":"PT536437530"}]}
```

An invalid number is a normal answer with status 200. A 4xx status means that
the request itself is wrong, for example because the country isn't supported. In
`generate`, only `country` is required, and the same `seed` always gives the
same numbers.

| Environment variable | Default | Meaning |
| --- | --- | --- |
| `VAT_PORT` | 8080 | Port to listen on |
| `VAT_MAX_COUNT` | 1000 | Most numbers that one request can generate, up to 100000 |

The service doesn't log requests, because the VAT number of a person is personal
data. The number is part of the address of `validate`, so check what any proxy
in front of the service logs.

The API has no authentication. Don't expose it to the internet.

After changing an endpoint, update `openapi.yaml`. A test fails if you forget:

```shell
sbt "server/Test/runMain io.github.birdofartemis.vat.server.writeOpenApi"
```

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

To build the Docker image and check it:

```shell
sbt server/stage
docker build --tag vat-server .
scripts/check_image.sh vat-server
```

## Compatibility

The `core` library works on Java 17 or later, in Scala 3.9 or later projects.
Scala 2.13 projects can't use it.

## Contributing

Changes go through a pull request, and the checks must pass before it can be
merged. Name branches `type/short-description`, for example
`feature/portuguese-vat` or `refactor/checksum`. [RELEASING.md](RELEASING.md)
explains how to publish a new version.

## License

[Apache License 2.0](LICENSE)
