package io.github.birdofartemis.vat.core

/** A valid VAT number.
  *
  * Valid means that it follows the country's rules. It doesn't mean that the
  * number has been issued to someone.
  *
  * @param compact
  *   the number without prefix, spaces or punctuation
  */
final case class VatNumber private[core] (
    country: CountryCode,
    prefix: String,
    compact: String,
    holderType: HolderType,
    confidence: Confidence
):

  /** The number with its country prefix. */
  def formatted: String = prefix + compact

/** Why a number is not valid. */
enum ValidationError:

  /** The number has no country prefix, and no country was given. */
  case MissingCountry

  case UnsupportedCountry(country: CountryCode)

  /** Both lengths leave out the prefix, spaces and punctuation. */
  case WrongLength(expected: Int, actual: Int)

  /** @param position
    *   counted from 1, without the prefix, spaces and punctuation
    */
  case UnexpectedCharacter(position: Int)

  /** No number in this country starts with these characters. */
  case UnexpectedStart

  case WrongCheckDigit

/** Why a number can't be generated. */
enum GenerationError:
  case UnsupportedCountry(country: CountryCode)

  /** The country's numbers don't identify this type of holder.
    *
    * @param supported
    *   the types that can be generated
    */
  case UnsupportedHolderType(
      requested: HolderType,
      supported: Set[HolderType]
  )
