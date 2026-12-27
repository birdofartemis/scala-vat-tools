package io.github.birdofartemis.vat.core

/** Fails if `core` stops being usable on Java 17. */
class JavaVersionSuite extends munit.FunSuite:

  test("tests are compiled for Java 17"):
    val path  = s"/${getClass.getName.replace('.', '/')}.class"
    val bytes = getClass.getResourceAsStream(path).readNBytes(8)
    // Bytes 6 and 7 of a class file hold its Java version: 61 is Java 17.
    assertEquals(bytes(7).toInt, 61)
