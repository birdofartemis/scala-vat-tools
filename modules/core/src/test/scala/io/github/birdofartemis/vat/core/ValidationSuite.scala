package io.github.birdofartemis.vat.core

import ValidationError.*

/** XA, XB and XC are made-up countries, described in `src/test/specs`. */
class ValidationSuite extends munit.FunSuite:

  private val vatNumbers = VatNumbers(TestSpecs.all)
  private val XA         = CountryCode("XA")
  private val XB         = CountryCode("XB")
  private val XC         = CountryCode("XC")

  // 1*5 + 2*4 + 3*3 + 4*2 = 30, 30 % 11 = 8, 11 - 8 = 3
  private val person =
    VatNumber(XB, "XP", "12343", HolderType.Person, Confidence.Checksum)

  test("a valid number has its holder type, confidence and both forms"):
    assertEquals(vatNumbers.validate(XB, "12343"), Right(person))
    assertEquals(person.compact, "12343")
    assertEquals(person.formatted, "XP12343")

  test("the country can come from the prefix"):
    assertEquals(vatNumbers.validate("XP12343"), Right(person))

  test("spaces, punctuation, case and prefix don't change the result"):
    val inputs =
      List("XP12343", "xp 12343", " 1.2-3 4\u00a03 ", "Xp-123.43\t")
    inputs.foreach: input =>
      assertEquals(vatNumbers.validate(XB, input), Right(person), input)

  test("a country without check digit only confirms the format"):
    assertEquals(
      vatNumbers.validate("xa u123ab"),
      Right(
        VatNumber(XA, "XA", "U123AB", HolderType.Unknown, Confidence.Format)
      )
    )

  test("the longest start decides the holder type"):
    // 2 is a person, but 27 is a company
    assertEquals(holderOf("24007"), Right(HolderType.Person))
    assertEquals(holderOf("27006"), Right(HolderType.Company))
    assertEquals(holderOf("09008"), Right(HolderType.Unknown))

  test("a check digit of 11 becomes 0"):
    // 1*5 + 1*4 + 0*3 + 1*2 = 11, 11 % 11 = 0, 11 - 0 = 11
    assert(vatNumbers.validate(XC, "11010").isRight)

  test("a check digit of 10 becomes 0 only where the country says so"):
    // 1*5 + 0*4 + 1*3 + 2*2 = 12, 12 % 11 = 1, 11 - 1 = 10
    assert(vatNumbers.validate(XC, "10120").isRight)
    assertEquals(vatNumbers.validate(XB, "10120"), Left(WrongCheckDigit))

  test("only one check digit is right"):
    val valid = ('0' to '9').filter: digit =>
      vatNumbers.validate(XB, s"1234$digit").isRight
    assertEquals(valid.toList, List('3'))

  test("wrong length"):
    assertEquals(vatNumbers.validate(XB, "1234"), Left(WrongLength(5, 4)))
    assertEquals(vatNumbers.validate(XB, "123433"), Left(WrongLength(5, 6)))
    assertEquals(vatNumbers.validate(XB, ""), Left(WrongLength(5, 0)))
    assertEquals(vatNumbers.validate("XP"), Left(WrongLength(5, 0)))

  test("unexpected characters, with their position"):
    assertEquals(
      vatNumbers.validate(XB, "12A43"),
      Left(UnexpectedCharacter(3))
    )
    assertEquals(
      vatNumbers.validate(XB, "1234X"),
      Left(UnexpectedCharacter(5))
    )
    assertEquals(
      vatNumbers.validate(XA, "V123AB"),
      Left(UnexpectedCharacter(1))
    )
    assertEquals(
      vatNumbers.validate(XA, "U1231B"),
      Left(UnexpectedCharacter(5))
    )

  test("digits and letters of other alphabets are not accepted"):
    // The first is an Arabic 1, the second a Cyrillic A
    assertEquals(
      vatNumbers.validate(XB, "\u06612343"),
      Left(UnexpectedCharacter(1))
    )
    assertEquals(
      vatNumbers.validate(XA, "U123\u0410B"),
      Left(UnexpectedCharacter(5))
    )

  test("a start that the country doesn't use"):
    assertEquals(vatNumbers.validate(XB, "30007"), Left(UnexpectedStart))

  test("unsupported or missing country"):
    val ZZ = CountryCode("zz")
    assertEquals(vatNumbers.validate(ZZ, "1"), Left(UnsupportedCountry(ZZ)))
    assertEquals(vatNumbers.validate("ZZ1"), Left(UnsupportedCountry(ZZ)))
    // XB's numbers start with XP, not XB
    assertEquals(vatNumbers.validate("XB12343"), Left(UnsupportedCountry(XB)))
    assertEquals(vatNumbers.validate("12343"), Left(MissingCountry))
    assertEquals(vatNumbers.validate(""), Left(MissingCountry))

  test("countryOf reads the prefix, even when the number is wrong"):
    assertEquals(vatNumbers.countryOf("xp 1"), Right(XB))
    assertEquals(
      vatNumbers.countryOf("ZZ1"),
      Left(UnsupportedCountry(CountryCode("ZZ")))
    )
    assertEquals(vatNumbers.countryOf("12343"), Left(MissingCountry))

  test("countries lists the rules, including the official sources"):
    assertEquals(
      vatNumbers.countries.map(_.country.value),
      List("XA", "XB", "XC")
    )
    val xa = vatNumbers.countries.head
    assertEquals(xa.name, "Test \"format only\" número")
    assertEquals(
      xa.sources,
      List(Source("Made up for tests", "https://example.com/xa", "2026-12-27"))
    )
    assertEquals(xa.holderTypes, Set(HolderType.Unknown))

  private def holderOf(number: String) =
    vatNumbers.validate(XB, number).map(_.holderType)
