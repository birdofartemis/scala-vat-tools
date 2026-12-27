// These apply to every module.
organization := "io.github.birdofartemis"
// The release workflow sets VERSION from the git tag.
version      := sys.env.getOrElse("VERSION", "0.0.0-SNAPSHOT")
scalaVersion := "3.9.0"
scalacOptions ++= Seq(
  "-deprecation",
  "-feature",
  "-unchecked",
  "-Werror"
)
libraryDependencies += "org.scalameta" %% "munit" % "1.3.7" % Test

lazy val root = (project in file("."))
  .aggregate(specCompiler, core, server)
  .settings(
    name           := "scala-vat-tools",
    publish / skip := true
  )

// Turns the country YAML files into Scala code. Only used by this build.
lazy val specCompiler = (project in file("modules/spec-compiler"))
  .settings(
    name           := "vat-spec-compiler",
    publish / skip := true,
    // Keep the version equal to the one in project/build.sbt
    libraryDependencies += "org.snakeyaml" % "snakeyaml-engine" % "3.2"
  )

// Validation and generation. Must not have runtime dependencies.
lazy val core = (project in file("modules/core"))
  .settings(
    name := "vat-core",
    // Built with JDK 25, but usable by projects running on Java 17 or later.
    scalacOptions ++= Seq("-java-output-version", "17"),
    Compile / sourceGenerators += Def.task {
      Def.uncached(
        SpecGenerator.generate(
          (LocalRootProject / baseDirectory).value / "specs",
          (Compile / sourceManaged).value,
          "Specs"
        )
      )
    }.taskValue,
    Test / sourceGenerators += Def.task {
      Def.uncached(
        SpecGenerator.generate(
          baseDirectory.value / "src" / "test" / "specs",
          (Test / sourceManaged).value,
          "TestSpecs"
        )
      )
    }.taskValue
  )

// HTTP API on top of core. Runs only in our own Docker image.
lazy val server = (project in file("modules/server"))
  .dependsOn(core)
  .enablePlugins(JavaAppPackaging)
  .settings(
    name           := "vat-server",
    publish / skip := true,
    libraryDependencies ++= Seq(
      "com.softwaremill.sttp.tapir"   %% "tapir-netty-server-sync" % "1.14.5",
      "com.softwaremill.sttp.tapir"   %% "tapir-jsoniter-scala"    % "1.14.5",
      "com.softwaremill.sttp.tapir"   %% "tapir-openapi-docs"      % "1.14.5",
      "com.softwaremill.sttp.apispec" %% "openapi-circe-yaml"      % "0.12.1",
      "com.github.plokhotnyuk.jsoniter-scala" %% "jsoniter-scala-macros" % "2.45.0",
      "org.slf4j" % "slf4j-simple" % "2.0.20" % Runtime
    )
  )
