package io.github.birdofartemis.vat.speccompiler

/** The contents of a country's YAML file, already checked. */
final case class SpecFile(
    country: String,
    name: String,
    prefix: String,
    format: List[Part],
    holders: List[Holder],
    sources: List[Source]
)

enum Part:
  case Literal(text: String)
  case Digits(count: Int)
  case Letters(count: Int)
  case WeightedMod11(weights: List[Int], tenAsZero: Boolean)

  def length: Int = this match
    case Literal(text)       => text.length
    case Digits(count)       => count
    case Letters(count)      => count
    case WeightedMod11(_, _) => 1

  /** How many digits this part adds for the check digits after it. */
  def digits: Int = this match
    case Literal(text) => text.count(c => c >= '0' && c <= '9')
    case Letters(_)    => 0
    case _             => length

/** @param holderType
  *   the name of a `HolderType` case in `core`
  */
final case class Holder(startsWith: String, holderType: String)

final case class Source(title: String, url: String, read: String)
