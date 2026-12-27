package io.github.birdofartemis.vat.server

import com.github.plokhotnyuk.jsoniter_scala.core.*
import com.github.plokhotnyuk.jsoniter_scala.macros.*
import io.github.birdofartemis.vat.core.*
import sttp.tapir.Schema
import sttp.tapir.SchemaType
import sttp.tapir.Validator

/** The answer to a validation. A number is either valid, with everything known
  * about it, or invalid, with the reason.
  */
final case class ValidateResponse(
    valid: Boolean,
    country: String,
    holderType: Option[HolderType] = None,
    confidence: Option[Confidence] = None,
    compact: Option[String] = None,
    formatted: Option[String] = None,
    reason: Option[InvalidReason] = None
)

/** Why a number is invalid.
  *
  * @param code
  *   a fixed text that programs can check
  * @param message
  *   an explanation for people, which may change
  */
final case class InvalidReason(code: InvalidCode, message: String)

enum InvalidCode:
  case WrongLength, UnexpectedCharacter, UnexpectedStart, WrongCheckDigit

final case class GenerateRequest(
    country: String,
    holderType: Option[HolderType] = None,
    count: Option[Int] = None,
    seed: Option[Long] = None
)

/** @param seed
  *   the seed that was used, to get the same numbers again
  */
final case class GenerateResponse(seed: Long, numbers: List[GeneratedNumber])

final case class GeneratedNumber(
    country: String,
    holderType: HolderType,
    confidence: Confidence,
    compact: String,
    formatted: String
)

final case class CountriesResponse(countries: List[Country])

final case class Country(
    country: String,
    name: String,
    prefix: String,
    confidence: Confidence,
    holderTypes: List[HolderType],
    sources: List[Source]
)

final case class Health(status: String)

final case class ApiError(code: ErrorCode, message: String)

enum ErrorCode:
  case InvalidRequest, MissingCountry, UnsupportedCountry,
    UnsupportedHolderType, NotFound, MethodNotAllowed, InternalError

/** How the API's types look in JSON and in the OpenAPI description. */
object Model:

  /** The largest whole number that JavaScript can hold without losing digits.
    */
  val MaxSeed: Long = 9007199254740991L

  /** The name of an enum value in JSON: `SoleTrader` becomes `sole_trader`. */
  def nameOf(value: scala.reflect.Enum): String =
    value.toString.replaceAll("(?<=[a-z])(?=[A-Z])", "_").toLowerCase

  /** Reads and writes an enum as snake case text. */
  private def enumCodec[E <: scala.reflect.Enum](
      values: Array[E]
  ): JsonValueCodec[E] =
    val byName = values.map(value => nameOf(value) -> value).toMap
    new JsonValueCodec[E]:
      def nullValue: E                                 = null.asInstanceOf[E]
      def encodeValue(value: E, out: JsonWriter): Unit =
        out.writeVal(nameOf(value))
      def decodeValue(in: JsonReader, default: E): E =
        byName.getOrElse(
          in.readString(null),
          in.decodeError(s"expected one of ${byName.keys.toList.sorted
              .mkString(", ")}")
        )

  private def enumSchema[E <: scala.reflect.Enum](
      name: String,
      values: Array[E]
  ): Schema[E] =
    Schema[E](SchemaType.SString(), Some(Schema.SName(name)))
      .validate(
        Validator.enumeration(
          values.toList,
          value => Some(nameOf(value))
        )
      )

  /** Tapir describes every list as optional, but ours are never left out. */
  private def alwaysPresent[A](schema: Schema[A]): Schema[A] =
    schema.copy(isOptional = false)

  given JsonValueCodec[HolderType]  = enumCodec(HolderType.values)
  given JsonValueCodec[Confidence]  = enumCodec(Confidence.values)
  given JsonValueCodec[InvalidCode] = enumCodec(InvalidCode.values)
  given JsonValueCodec[ErrorCode]   = enumCodec(ErrorCode.values)

  given Schema[HolderType]  = enumSchema("HolderType", HolderType.values)
  given Schema[Confidence]  = enumSchema("Confidence", Confidence.values)
  given Schema[InvalidCode] = enumSchema("InvalidCode", InvalidCode.values)
  given Schema[ErrorCode]   = enumSchema("ErrorCode", ErrorCode.values)

  given JsonValueCodec[ValidateResponse] = JsonCodecMaker.make
  // An unknown field is an error, so that a misspelt name is not ignored.
  given JsonValueCodec[GenerateRequest] = JsonCodecMaker.make(
    CodecMakerConfig.withSkipUnexpectedFields(false)
  )
  given JsonValueCodec[GenerateResponse]  = JsonCodecMaker.make
  given JsonValueCodec[CountriesResponse] = JsonCodecMaker.make
  given JsonValueCodec[Health]            = JsonCodecMaker.make
  given JsonValueCodec[ApiError]          = JsonCodecMaker.make

  given Schema[InvalidReason]    = Schema.derived
  given Schema[ValidateResponse] = Schema
    .derived[ValidateResponse]
    .modify(_.reason)(_.description("Only when the number is invalid"))
  given Schema[GenerateRequest] = Schema
    .derived[GenerateRequest]
    .modify(_.country)(_.description("ISO 3166 code").encodedExample("PT"))
    .modify(_.holderType)(
      _.description("Any type that the country has, by default")
    )
    .modify(_.count)(
      _.description(
        "How many numbers, 1 by default. The largest value is " +
          s"${Config.DefaultMaxCount}, unless the service sets another one"
      )
    )
    .modify(_.seed)(
      _.description(
        "The same seed always gives the same numbers. It must be between 0 " +
          s"and $MaxSeed, and is random by default"
      )
    )
  given Schema[GeneratedNumber]  = Schema.derived
  given Schema[GenerateResponse] = Schema
    .derived[GenerateResponse]
    .modify(_.seed)(
      _.description("The seed that was used, to get the same numbers again")
    )
    .modify(_.numbers)(alwaysPresent)
  given Schema[Source]  = Schema.derived
  given Schema[Country] = Schema
    .derived[Country]
    .modify(_.holderTypes)(alwaysPresent)
    .modify(_.sources)(alwaysPresent)
  given Schema[CountriesResponse] = Schema
    .derived[CountriesResponse]
    .modify(_.countries)(alwaysPresent)
  given Schema[Health]   = Schema.derived
  given Schema[ApiError] = Schema.derived
