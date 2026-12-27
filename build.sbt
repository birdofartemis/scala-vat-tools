ThisBuild / organization := "io.github.birdofartemis"
ThisBuild / version      := "0.1.0-SNAPSHOT"
ThisBuild / scalaVersion := "2.13.18"

lazy val root = (project in file("."))
  .aggregate(core, server)
  .settings(
    name           := "scala-vat-tools",
    publish / skip := true
  )

// Validation and generation. Must not have runtime dependencies.
lazy val core = (project in file("modules/core"))
  .settings(name := "vat-core")

// HTTP API on top of core.
lazy val server = (project in file("modules/server"))
  .dependsOn(core)
  .settings(
    name           := "vat-server",
    publish / skip := true
  )
