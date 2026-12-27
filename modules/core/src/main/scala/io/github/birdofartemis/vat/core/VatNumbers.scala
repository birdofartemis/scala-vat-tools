package io.github.birdofartemis.vat.core

import scala.util.Random

/** Validates and generates VAT numbers.
  *
  * {{{
  * VatNumbers.validate("PT 123 456 789")
  * VatNumbers.validate(CountryCode("PT"), "123456789")
  * VatNumbers.generate(CountryCode("PT"), HolderType.Person, seed = 42)
  * }}}
  */
object VatNumbers extends VatNumbers(Specs.all)

sealed class VatNumbers private[core] (specs: List[Spec]):

  private val byCountry = specs.map(spec => spec.country -> spec).toMap
  private val byPrefix  = specs.map(spec => spec.prefix -> spec).toMap

  /** The rules of every supported country, sorted by country code. */
  val countries: List[Spec] = specs.sortBy(_.country.value)

  /** Validates a number that starts with its country prefix. Spaces, dots,
    * dashes and lower case are accepted.
    */
  def validate(number: String): Either[ValidationError, VatNumber] =
    countryOf(number).flatMap(validate(_, number))

  /** The country in the prefix of a number, which may still be invalid. */
  def countryOf(number: String): Either[ValidationError, CountryCode] =
    val prefix = Validator.normalise(number).take(2)
    byPrefix.get(prefix) match
      case Some(spec) => Right(spec.country)
      case None if prefix.length == 2 && prefix.forall(Validator.isLetter) =>
        Left(ValidationError.UnsupportedCountry(CountryCode(prefix)))
      case None => Left(ValidationError.MissingCountry)

  /** Validates a number of the given country, with or without its prefix.
    * Spaces, dots, dashes and lower case are accepted.
    */
  def validate(
      country: CountryCode,
      number: String
  ): Either[ValidationError, VatNumber] =
    byCountry.get(country) match
      case Some(spec) =>
        val clean = Validator.normalise(number)
        Validator.validate(spec, clean.stripPrefix(spec.prefix))
      case None => Left(ValidationError.UnsupportedCountry(country))

  /** Generates a random valid number, for use in tests.
    *
    * The number follows the country's rules, so it could match one that belongs
    * to a real person or company. Don't use it as if it were theirs.
    */
  def generate(country: CountryCode): Either[GenerationError, VatNumber] =
    generate(country, Random.nextLong())

  /** Like [[generate]], but the same seed always gives the same number. */
  def generate(
      country: CountryCode,
      seed: Long
  ): Either[GenerationError, VatNumber] =
    byCountry
      .get(country)
      .toRight(GenerationError.UnsupportedCountry(country))
      .map(spec => Generator.generate(spec, None, seed))

  /** Generates a random valid number for one type of holder. */
  def generate(
      country: CountryCode,
      holderType: HolderType
  ): Either[GenerationError, VatNumber] =
    generate(country, holderType, Random.nextLong())

  /** Generates a valid number for one type of holder. The same seed always
    * gives the same number.
    */
  def generate(
      country: CountryCode,
      holderType: HolderType,
      seed: Long
  ): Either[GenerationError, VatNumber] =
    byCountry.get(country) match
      case None => Left(GenerationError.UnsupportedCountry(country))
      case Some(spec) if !spec.holderTypes(holderType) =>
        Left(
          GenerationError.UnsupportedHolderType(holderType, spec.holderTypes)
        )
      case Some(spec) => Right(Generator.generate(spec, Some(holderType), seed))
