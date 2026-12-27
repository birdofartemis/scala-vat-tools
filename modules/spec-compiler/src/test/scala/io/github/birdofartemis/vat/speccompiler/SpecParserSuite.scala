package io.github.birdofartemis.vat.speccompiler

class SpecParserSuite extends munit.FunSuite:

  private val valid =
    """country: XB
      |prefix: XP
      |name: Test
      |format:
      |  - literal: U
      |  - digits: 2
      |  - check: weighted-mod-11
      |    weights: [3, 2]
      |    ten: 0
      |holders:
      |  - type: sole_trader
      |    startsWith: [U1, U05]
      |sources:
      |  - title: Law
      |    url: https://example.com/law
      |    read: 2026-12-27
      |""".stripMargin

  test("a valid file"):
    assertEquals(
      SpecParser.parse("XB.yaml", valid),
      Right(
        SpecFile(
          country = "XB",
          name = "Test",
          prefix = "XP",
          format = List(
            Part.Literal("U"),
            Part.Digits(2),
            Part.WeightedMod11(List(3, 2), tenAsZero = true)
          ),
          holders =
            List(Holder("U1", "SoleTrader"), Holder("U05", "SoleTrader")),
          sources = List(Source("Law", "https://example.com/law", "2026-12-27"))
        )
      )
    )

  test("the prefix is the country code unless the file says otherwise"):
    val parsed = SpecParser.parse("XB.yaml", valid.replace("prefix: XP\n", ""))
    assertEquals(parsed.map(_.prefix), Right("XB"))

  test("Norway's code is not read as false"):
    val norway = valid.replace("country: XB", "country: NO")
    assertEquals(
      SpecParser.parse("NO.yaml", norway).map(_.country),
      Right("NO")
    )

  // What to change in the valid file, and the error it should give
  private val mistakes = List(
    ("country: XB", "country: XC", "match the file name"),
    ("prefix: XP", "prefix: xp", "prefix must be"),
    ("name: Test", "name: ''", "needs a text in 'name'"),
    ("name: Test", "nome: Test", "unknown field 'nome'"),
    ("literal: U", "literal: u", "literal can only have"),
    ("literal: U", "symbols: 3", "each format item must be"),
    ("digits: 2", "digits: 0", "digits must be a number"),
    ("digits: 2", "digits: two", "digits must be a number"),
    ("digits: 2", "digits: 3", "check has 2 weights for 3 digits"),
    ("weighted-mod-11", "luhn", "unknown check algorithm 'luhn'"),
    ("ten: 0", "ten: 1", "ten must be 0 or invalid"),
    ("sole_trader", "robot", "unknown holder type 'robot'"),
    ("U05", "U1", "startsWith 'U1' is there more than once"),
    ("U05", "05", "startsWith '05' doesn't fit"),
    ("U05", "U123", "startsWith 'U123' doesn't fit"),
    ("https://", "http://", "must be an https link"),
    ("2026-12-27", "yesterday", "must be a date"),
    ("country: XB", "country: [", "XB.yaml: ")
  )

  mistakes.foreach: (before, after, expected) =>
    test(s"rejects '$after' in place of '$before'"):
      val file = valid.replace(before, after)
      SpecParser.parse("XB.yaml", file) match
        case Right(spec)  => fail(s"accepted: $spec")
        case Left(errors) =>
          assert(errors.exists(_.contains(expected)), errors)

  test("rejects a file without official sources"):
    val withoutSources = valid.take(valid.indexOf("sources:"))
    val expected       =
      "XB.yaml: the file needs a list with at least one item in 'sources'"
    assertEquals(
      SpecParser.parse("XB.yaml", withoutSources),
      Left(List(expected))
    )
    assertEquals(
      SpecParser.parse("XB.yaml", withoutSources + "sources: []\n"),
      Left(List(expected))
    )

  test("reports every mistake at once"):
    val file   = valid.replace("ten: 0", "ten: 1").replace("name: Test\n", "")
    val errors = SpecParser.parse("XB.yaml", file).left.getOrElse(Nil)
    assertEquals(errors.length, 2)

  test("rejects a file that isn't a set of fields"):
    assert(SpecParser.parse("XB.yaml", "just text").isLeft)
    assert(SpecParser.parse("XB.yaml", "").isLeft)
