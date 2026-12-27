package io.github.birdofartemis.vat.server

class ConfigSuite extends munit.FunSuite:

  test("everything has a default"):
    assertEquals(Config.from(Map.empty), Right(Config(8080, 1000)))

  test("environment variables change the defaults"):
    assertEquals(
      Config.from(Map("VAT_PORT" -> "9000", "VAT_MAX_COUNT" -> "5")),
      Right(Config(9000, 5))
    )

  test("a wrong value is explained"):
    assertEquals(
      Config.from(Map("VAT_PORT" -> "http")),
      Left("VAT_PORT must be a number between 1 and 65535, not 'http'")
    )
    assert(Config.from(Map("VAT_MAX_COUNT" -> "0")).isLeft)
