package io.github.birdofartemis.vat.core

import HolderType.*
import ValidationError.*

/** The numbers are made up, except for the example in the official source and
  * those of two public bodies, which the official journal publishes.
  */
class PortugalSuite extends munit.FunSuite:

  private val PT = CountryCode("PT")

  // From the European Commission's description of the check digit
  private val officialExample = "299999998"

  List(
    officialExample -> Person,
    "123456789"     -> Person,
    "199999996"     -> Person,
    "399999990"     -> Person,      // the calculation gives 10, which becomes 0
    "499999991"     -> Person,
    "459999990"     -> Person,      // the calculation gives 11, which becomes 0
    "799999997"     -> Other,
    "503539473"     -> LegalEntity, // municipality of Albufeira
    "600072525"     -> PublicBody,  // Polícia Judiciária
    "899999999"     -> SoleTrader,
    "909999996"     -> Other,
    "919999999"     -> Other,
    "989999998"     -> Other,
    "999999990"     -> Other,
    "929999991"     -> Unknown
  ).foreach: (number, holderType) =>
    test(s"$number is valid, and its holder is $holderType"):
      assertEquals(
        VatNumbers.validate(PT, number),
        Right(VatNumber(PT, "PT", number, holderType, Confidence.Checksum))
      )

  test("the prefix and spaces are optional"):
    val expected = VatNumbers.validate(PT, officialExample)
    List("PT299999998", "pt 299 999 998", "PT-299.999.998").foreach: input =>
      assertEquals(VatNumbers.validate(PT, input), expected)
      assertEquals(VatNumbers.validate(input), expected)

  test("every other check digit is wrong"):
    ('0' to '9')
      .filter(_ != officialExample.last)
      .foreach: digit =>
        assertEquals(
          VatNumbers.validate(PT, officialExample.init + digit),
          Left(WrongCheckDigit)
        )

  test("no number starts with 0"):
    assertEquals(VatNumbers.validate(PT, "012345679"), Left(UnexpectedStart))

  test("wrong length and letters"):
    assertEquals(
      VatNumbers.validate(PT, "12345678"),
      Left(WrongLength(9, 8))
    )
    assertEquals(
      VatNumbers.validate(PT, "1234567890"),
      Left(WrongLength(9, 10))
    )
    assertEquals(
      VatNumbers.validate(PT, "12345678A"),
      Left(UnexpectedCharacter(9))
    )

  test("companies can't be told apart from other legal entities"):
    assertEquals(
      VatNumbers.generate(PT, Company),
      Left(
        GenerationError.UnsupportedHolderType(
          Company,
          Set(Person, SoleTrader, LegalEntity, PublicBody, Other, Unknown)
        )
      )
    )
