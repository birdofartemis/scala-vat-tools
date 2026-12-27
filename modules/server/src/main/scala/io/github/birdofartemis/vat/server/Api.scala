package io.github.birdofartemis.vat.server

import scala.util.Random

import io.github.birdofartemis.vat.core.*
import sttp.shared.Identity
import sttp.tapir.server.ServerEndpoint

/** What each endpoint does. The VAT rules are all in `core`. */
final class Api(maxCount: Int):

  val endpoints: List[ServerEndpoint[Any, Identity]] =
    List[ServerEndpoint[Any, Identity]](
      Endpoints.validate.handle(validate),
      Endpoints.generate.handle(generate),
      Endpoints.countries.handleSuccess(_ => countries),
      Endpoints.health.handleSuccess(_ => Health("ok")),
      Endpoints.openApi.handleSuccess(_ => Endpoints.openApiYaml)
    )

  private def validate(
      number: String,
      country: Option[String]
  ): Either[ApiError, ValidateResponse] =
    val code = country match
      case Some(code) => Right(CountryCode(code))
      case None       =>
        VatNumbers
          .countryOf(number)
          .left
          .map:
            case ValidationError.UnsupportedCountry(code) => unsupported(code)
            case _                                        =>
              ApiError(
                ErrorCode.MissingCountry,
                "Start the number with its country prefix, or add ?country="
              )
    code.flatMap(validateIn(_, number))

  private def validateIn(
      country: CountryCode,
      number: String
  ): Either[ApiError, ValidateResponse] =
    def invalid(code: InvalidCode, message: String) =
      Right(
        ValidateResponse(
          valid = false,
          country = country.value,
          reason = Some(InvalidReason(code, message))
        )
      )

    VatNumbers.validate(country, number) match
      case Right(valid) =>
        Right(
          ValidateResponse(
            valid = true,
            country = valid.country.value,
            holderType = Some(valid.holderType),
            confidence = Some(valid.confidence),
            compact = Some(valid.compact),
            formatted = Some(valid.formatted)
          )
        )
      case Left(ValidationError.WrongLength(expected, actual)) =>
        invalid(
          InvalidCode.WrongLength,
          s"Without the prefix, the number must have $expected characters, " +
            s"but it has $actual"
        )
      case Left(ValidationError.UnexpectedCharacter(position)) =>
        invalid(
          InvalidCode.UnexpectedCharacter,
          s"Without the prefix, character $position is of the wrong kind"
        )
      case Left(ValidationError.UnexpectedStart) =>
        invalid(
          InvalidCode.UnexpectedStart,
          "No number of this country starts like this"
        )
      case Left(ValidationError.WrongCheckDigit) =>
        invalid(InvalidCode.WrongCheckDigit, "The check digit is wrong")
      case Left(
            ValidationError.UnsupportedCountry(_) |
            ValidationError.MissingCountry
          ) =>
        Left(unsupported(country))

  private def generate(
      request: GenerateRequest
  ): Either[ApiError, GenerateResponse] =
    val count = request.count.getOrElse(1)
    val seed  = request.seed.getOrElse(Random.nextLong(Model.MaxSeed + 1))
    if count < 1 || count > maxCount then
      Left(
        ApiError(
          ErrorCode.InvalidRequest,
          s"count must be between 1 and $maxCount"
        )
      )
    else if seed < 0 || seed > Model.MaxSeed then
      Left(
        ApiError(
          ErrorCode.InvalidRequest,
          s"seed must be between 0 and ${Model.MaxSeed}"
        )
      )
    else
      val country = CountryCode(request.country)

      def number(index: Int) =
        // Spread out, so that seeds 1 and 2 don't share most of their numbers.
        // The first number is the one that core gives for the same seed.
        val ownSeed = seed + index * 0xd1342543de82ef95L
        request.holderType match
          case Some(holder) => VatNumbers.generate(country, holder, ownSeed)
          case None         => VatNumbers.generate(country, ownSeed)

      number(0) match
        case Left(GenerationError.UnsupportedCountry(code)) =>
          Left(unsupported(code))
        case Left(GenerationError.UnsupportedHolderType(_, supported)) =>
          Left(
            ApiError(
              ErrorCode.UnsupportedHolderType,
              s"${country.value} numbers only identify these holder types: " +
                sorted(supported).map(Model.nameOf).mkString(", ")
            )
          )
        case Right(_) =>
          val numbers = Iterator
            .from(0)
            .flatMap(number(_).toOption)
            .distinct
            .take(count)
            .map: generated =>
              GeneratedNumber(
                country = generated.country.value,
                holderType = generated.holderType,
                confidence = generated.confidence,
                compact = generated.compact,
                formatted = generated.formatted
              )
          Right(GenerateResponse(seed, numbers.toList))

  private def countries: CountriesResponse =
    CountriesResponse(
      VatNumbers.countries.map: spec =>
        Country(
          country = spec.country.value,
          name = spec.name,
          prefix = spec.prefix,
          confidence = spec.confidence,
          holderTypes = sorted(spec.holderTypes),
          sources = spec.sources
        )
    )

  private def sorted(types: Set[HolderType]): List[HolderType] =
    types.toList.sortBy(_.ordinal)

  private def unsupported(country: CountryCode): ApiError =
    ApiError(
      ErrorCode.UnsupportedCountry,
      s"${country.value} is not supported. See /v1/countries"
    )
