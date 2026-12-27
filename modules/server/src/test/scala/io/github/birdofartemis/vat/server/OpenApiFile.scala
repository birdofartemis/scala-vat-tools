package io.github.birdofartemis.vat.server

import java.nio.file.Files
import java.nio.file.Path

/** Updates `openapi.yaml` after a change to the endpoints:
  *
  * {{{
  * sbt "server/Test/runMain io.github.birdofartemis.vat.server.writeOpenApi"
  * }}}
  */
@main def writeOpenApi(): Unit =
  Files.writeString(OpenApiFile.path, Endpoints.openApiYaml)

object OpenApiFile:
  val path: Path = Path.of("openapi.yaml")
