// The build runs the spec compiler to generate code for core. It is also a
// normal module, so that it has tests.
Compile / unmanagedSourceDirectories +=
  baseDirectory.value.getParentFile / "modules" / "spec-compiler" / "src" / "main" / "scala"

libraryDependencies += "org.snakeyaml" % "snakeyaml-engine" % "3.2"
