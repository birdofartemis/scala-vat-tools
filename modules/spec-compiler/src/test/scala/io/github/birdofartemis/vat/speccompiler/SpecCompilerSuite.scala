package io.github.birdofartemis.vat.speccompiler

import java.nio.file.Files
import java.nio.file.Path

/** The generated code itself is tested in `core`, which compiles and uses it.
  */
class SpecCompilerSuite extends munit.FunSuite:

  private val folder = FunFixture[Path](
    setup = _ => Files.createTempDirectory("specs"),
    teardown = folder =>
      folder.toFile.listFiles.foreach(_.delete())
      Files.delete(folder)
  )

  private def spec(country: String, prefix: String) =
    s"""country: $country
       |prefix: $prefix
       |name: Test
       |format: [{ digits: 2 }]
       |sources:
       |  - { title: Law, url: "https://example.com", read: 2026-12-27 }
       |""".stripMargin

  folder.test("a folder without specs gives an empty list"): folder =>
    Files.writeString(folder.resolve("README.md"), "Not a spec")
    val code = SpecCompiler.compile(folder, "Specs").toOption.get
    assert(code.contains("object Specs:"), code)
    assert(code.contains("val all: List[Spec] = List()"), code)

  folder.test("reports the mistakes of every file"): folder =>
    Files.writeString(folder.resolve("XA.yaml"), "country: XA")
    Files.writeString(folder.resolve("XB.yaml"), "country: XB")
    val errors = SpecCompiler.compile(folder, "Specs").left.getOrElse(Nil)
    assert(errors.exists(_.startsWith("XA.yaml: ")), errors)
    assert(errors.exists(_.startsWith("XB.yaml: ")), errors)

  folder.test("two countries can't have the same prefix"): folder =>
    Files.writeString(folder.resolve("XA.yaml"), spec("XA", "XP"))
    Files.writeString(folder.resolve("XB.yaml"), spec("XB", "XP"))
    assertEquals(
      SpecCompiler.compile(folder, "Specs"),
      Left(List("XA and XB have the same prefix, XP"))
    )
