package io.github.birdofartemis.vat.core

/** The VAT number rules of one country, generated from `specs/<country>.yaml`.
  *
  * @param prefix
  *   the letters written before the number, usually the country code
  * @param segments
  *   the parts of the number, in order and without the prefix
  * @param holderRules
  *   how the first characters tell who the number belongs to. When there are
  *   rules, a valid number must match one of them. When there are none, the
  *   number doesn't say who holds it.
  * @param sources
  *   the official documents behind the rules
  */
final case class Spec(
    country: CountryCode,
    name: String,
    prefix: String,
    segments: List[Segment],
    holderRules: List[HolderRule],
    sources: List[Source]
):

  /** Length of the number without the prefix. */
  val length: Int = segments.map(_.length).sum

  val confidence: Confidence =
    val hasCheckDigit = segments.exists:
      case Segment.Check(_) => true
      case _                => false
    if hasCheckDigit then Confidence.Checksum else Confidence.Format

  /** The holder types this country's numbers can tell apart. */
  val holderTypes: Set[HolderType] =
    if holderRules.isEmpty then Set(HolderType.Unknown)
    else holderRules.map(_.holderType).toSet

  /** The holder type of a number, or `None` if no number can start like this.
    * The longest matching start wins.
    */
  private[core] def holderOf(compact: String): Option[HolderType] =
    if holderRules.isEmpty then Some(HolderType.Unknown)
    else
      holderRules
        .filter(rule => compact.startsWith(rule.startsWith))
        .maxByOption(_.startsWith.length)
        .map(_.holderType)

/** One part of a VAT number. */
enum Segment:
  case Literal(text: String)
  case Digits(count: Int)
  case Letters(count: Int)

  /** One digit, calculated from all the digits before it. */
  case Check(algorithm: CheckAlgorithm)

  def length: Int = this match
    case Literal(text)  => text.length
    case Digits(count)  => count
    case Letters(count) => count
    case Check(_)       => 1

final case class HolderRule(startsWith: String, holderType: HolderType)

/** Who a VAT number belongs to. */
enum HolderType:
  case Person, SoleTrader, Company, PublicBody

  /** A company, association, public body or other organisation, when the number
    * doesn't tell them apart.
    */
  case LegalEntity

  /** The number identifies the holder as something else. */
  case Other

  /** The number doesn't say, or no official source explains it. */
  case Unknown

/** How much a successful validation proves. */
enum Confidence:

  /** The format and the check digit are right. */
  case Checksum

  /** Only the format is right, because the country has no published check digit
    * calculation.
    */
  case Format

/** An official document that supports a country's rules.
  *
  * @param read
  *   the date it was read, as `yyyy-mm-dd`
  */
final case class Source(title: String, url: String, read: String)
