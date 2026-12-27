package io.github.birdofartemis.vat.core

import scala.annotation.tailrec

private[core] object Validator:

  def isDigit(c: Char): Boolean  = c >= '0' && c <= '9'
  def isLetter(c: Char): Boolean = c >= 'A' && c <= 'Z'

  /** Removes spaces, dots and dashes, and changes letters to upper case. */
  def normalise(input: String): String =
    input
      .filterNot(c => c.isWhitespace || c.isSpaceChar || c == '.' || c == '-')
      .map(_.toUpper)

  /** Validates a normalised number without its prefix. */
  def validate(
      spec: Spec,
      compact: String
  ): Either[ValidationError, VatNumber] =
    for
      _ <- Either.cond(
        compact.length == spec.length,
        (),
        ValidationError.WrongLength(spec.length, compact.length)
      )
      _          <- checkCharacters(spec, compact)
      holderType <- spec
        .holderOf(compact)
        .toRight(ValidationError.UnexpectedStart)
      _ <- Either.cond(
        checkDigitsMatch(spec.segments, compact, ""),
        (),
        ValidationError.WrongCheckDigit
      )
    yield VatNumber(
      spec.country,
      spec.prefix,
      compact,
      holderType,
      spec.confidence
    )

  private def checkCharacters(
      spec: Spec,
      compact: String
  ): Either[ValidationError, Unit] =
    val allowed: List[Char => Boolean] = spec.segments.flatMap:
      case Segment.Literal(text) =>
        text.toList.map(expected => (c: Char) => c == expected)
      case Segment.Digits(count)  => List.fill(count)(isDigit)
      case Segment.Letters(count) => List.fill(count)(isLetter)
      case Segment.Check(_)       => List(isDigit)
    compact
      .zip(allowed)
      .indexWhere((c, isAllowed) => !isAllowed(c)) match
      case -1    => Right(())
      case index => Left(ValidationError.UnexpectedCharacter(index + 1))

  /** @param digits
    *   the digits found so far, which the next check digit depends on
    */
  @tailrec
  private def checkDigitsMatch(
      segments: List[Segment],
      rest: String,
      digits: String
  ): Boolean =
    segments match
      case Nil => true
      case Segment.Check(algorithm) :: _
          if algorithm.compute(digits) != rest.headOption =>
        false
      case segment :: next =>
        val (part, remaining) = rest.splitAt(segment.length)
        checkDigitsMatch(next, remaining, digits + part.filter(isDigit))
