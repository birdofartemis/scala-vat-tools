package io.github.birdofartemis.vat.core

/** A way to calculate a check digit. */
enum CheckAlgorithm:

  /** Multiplies each digit by its weight and adds the results. The check digit
    * is 11 minus the remainder of dividing that sum by 11, where 11 becomes 0.
    *
    * @param tenAsZero
    *   what happens when the result is 10, which doesn't fit in one digit:
    *   `true` makes it 0, `false` means that such a number is never issued
    */
  case WeightedMod11(weights: List[Int], tenAsZero: Boolean)

  /** The check digit, or `None` if these digits can't have one. */
  private[core] def compute(digits: String): Option[Char] = this match
    case WeightedMod11(weights, tenAsZero) =>
      val sum = digits.map(_ - '0').zip(weights).map(_ * _).sum
      11 - sum % 11 match
        case 11    => Some('0')
        case 10    => Option.when(tenAsZero)('0')
        case digit => Some(('0' + digit).toChar)
