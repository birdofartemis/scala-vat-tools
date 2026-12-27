package io.github.birdofartemis.vat.core

/** Proves that the test setup works. Replace it with real tests in #7. */
class BuildSuite extends munit.FunSuite:

  test("tests are compiled for Java 17"):
    val path  = s"/${getClass.getName.replace('.', '/')}.class"
    val bytes = getClass.getResourceAsStream(path).readNBytes(8)
    // Bytes 6 and 7 of a class file hold its Java version: 61 is Java 17.
    assertEquals(bytes(7).toInt, 61)
