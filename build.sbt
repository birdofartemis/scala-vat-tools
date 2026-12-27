// These apply to every module.
organization := "io.github.birdofartemis"
version      := "0.1.0-SNAPSHOT"
scalaVersion := "3.9.0"
scalacOptions ++= Seq(
  "-deprecation",
  "-feature",
  "-unchecked",
  "-Werror"
)
libraryDependencies += "org.scalameta" %% "munit" % "1.3.7" % Test

lazy val root = (project in file("."))
  .aggregate(core, server)
  .settings(
    name           := "scala-vat-tools",
    publish / skip := true
  )

// Validation and generation. Must not have runtime dependencies.
lazy val core = (project in file("modules/core"))
  .settings(
    name := "vat-core",
    // Built with JDK 25, but usable by projects running on Java 17 or later.
    scalacOptions ++= Seq("-java-output-version", "17")
  )

// HTTP API on top of core. Runs only in our own Docker image.
lazy val server = (project in file("modules/server"))
  .dependsOn(core)
  .settings(
    name           := "vat-server",
    publish / skip := true
  )
