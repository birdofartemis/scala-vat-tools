package io.github.birdofartemis.vat.core

/** Runs on the made-up countries and on every real one. */
class GenerationSuite extends munit.FunSuite:

  private val seeds = 0L until 500L
  private val XB    = CountryCode("XB")
  private val made  = VatNumbers(TestSpecs.all)

  for
    vatNumbers <- List(made, VatNumbers)
    spec       <- vatNumbers.countries
  do
    val country = spec.country

    test(s"${country.value}: generated numbers are valid"):
      seeds.foreach: seed =>
        val number = vatNumbers.generate(country, seed).toOption.get
        assertEquals(vatNumbers.validate(number.formatted), Right(number))
        assertEquals(
          vatNumbers.validate(country, number.compact),
          Right(number)
        )

    test(s"${country.value}: generated numbers have the requested holder"):
      for
        holderType <- spec.holderTypes
        seed       <- seeds
      do
        val number =
          vatNumbers.generate(country, holderType, seed).toOption.get
        assertEquals(number.holderType, holderType)
        assertEquals(vatNumbers.validate(number.formatted), Right(number))

  // These exact numbers may be in our users' tests. If this fails, the change
  // to the generator breaks them.
  test("the same seed gives the same number in every release"):
    val numbers = (1L to 5L).map: seed =>
      made.generate(XB, seed).toOption.get.compact
    assertEquals(
      numbers.toList,
      List("19054", "16160", "27197", "27472", "09164")
    )

  test("different seeds give different numbers"):
    val numbers = seeds.map(seed => made.generate(CountryCode("XA"), seed))
    assert(numbers.distinct.length > 490)

  test("without a seed, numbers are random and valid"):
    val number = made.generate(XB, HolderType.Company).toOption.get
    assertEquals(number.holderType, HolderType.Company)
    assert(made.generate(XB).isRight)

  test("every start of a holder type is used"):
    val starts = seeds
      .map(seed => made.generate(XB, HolderType.Company, seed).toOption.get)
      .map(_.compact.head)
    assertEquals(starts.toSet, Set('5', '2'))

  test("a holder type that the country doesn't have"):
    val supported =
      Set(HolderType.Person, HolderType.Company, HolderType.Unknown)
    assertEquals(
      made.generate(XB, HolderType.PublicBody),
      Left(
        GenerationError.UnsupportedHolderType(HolderType.PublicBody, supported)
      )
    )

  test("an unsupported country"):
    val ZZ = CountryCode("ZZ")
    assertEquals(
      made.generate(ZZ),
      Left(GenerationError.UnsupportedCountry(ZZ))
    )
    assertEquals(
      made.generate(ZZ, HolderType.Person),
      Left(GenerationError.UnsupportedCountry(ZZ))
    )
