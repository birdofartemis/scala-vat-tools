package io.github.birdofartemis.vat.core

import scala.annotation.tailrec

private[core] object Generator:

  private val MaxAttempts = 1000

  /** Generates a number that [[Validator]] accepts.
    *
    * @param holderType
    *   one of the spec's holder types, or `None` for any of them
    */
  def generate(
      spec: Spec,
      holderType: Option[HolderType],
      seed: Long
  ): VatNumber =
    val random = SeededRandom(seed)
    val starts = spec.holderRules
      .filter(rule => holderType.forall(_ == rule.holderType))
      .map(_.startsWith)

    // Some attempts fail: the digits may have no check digit, or a longer start
    // that belongs to another holder type may appear by chance.
    @tailrec
    def attempt(left: Int): VatNumber =
      if left == 0 then
        throw IllegalStateException(
          s"No valid ${spec.country.value} number found, so its spec is wrong"
        )
      val start  = if starts.isEmpty then "" else random.pick(starts)
      val result = Validator
        .validate(spec, build(spec, start, random))
        .toOption
        .filter(number => holderType.forall(_ == number.holderType))
      result match
        case Some(number) => number
        case None         => attempt(left - 1)

    attempt(MaxAttempts)

  /** Builds a number that starts with `start`, which may turn out invalid. */
  private def build(
      spec: Spec,
      start: String,
      random: SeededRandom
  ): String =
    spec.segments.foldLeft(""): (built, segment) =>
      val fixed = start.slice(built.length, built.length + segment.length)
      val part  = segment match
        case Segment.Literal(text) => text
        case Segment.Digits(count) =>
          fixed + random.string('0' to '9', count - fixed.length)
        case Segment.Letters(count) =>
          fixed + random.string('A' to 'Z', count - fixed.length)
        case Segment.Check(algorithm) =>
          val digits = built.filter(Validator.isDigit)
          algorithm.compute(digits).fold("?")(_.toString)
      built + part

/** Random numbers that depend only on the seed (the SplitMix64 algorithm).
  *
  * It is written here because users keep generated numbers in their tests, so
  * they must not change with the Java or Scala version.
  */
private[core] final class SeededRandom(seed: Long):

  private var state = seed

  def pick[A](values: IndexedSeq[A]): A = values(below(values.length))
  def pick[A](values: List[A]): A       = values(below(values.length))

  def string(alphabet: IndexedSeq[Char], length: Int): String =
    List.fill(length)(pick(alphabet)).mkString

  private def below(bound: Int): Int =
    java.lang.Long.remainderUnsigned(next(), bound.toLong).toInt

  private def next(): Long =
    state += 0x9e3779b97f4a7c15L
    val a = (state ^ (state >>> 30)) * 0xbf58476d1ce4e5b9L
    val b = (a ^ (a >>> 27)) * 0x94d049bb133111ebL
    b ^ (b >>> 31)
