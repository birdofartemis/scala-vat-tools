package io.github.birdofartemis.vat.core

import java.nio.file.Files
import java.nio.file.Path

/** Writes many numbers of every country with our verdict on each, one
  * `country,number,true|false` per line. `scripts/compare_with_stdnum.py`
  * compares them with another library.
  */
object Verdicts:

  def main(args: Array[String]): Unit =
    val lines =
      for
        spec   <- VatNumbers.countries
        seed   <- 1L to 1000L
        valid  <- VatNumbers.generate(spec.country, seed).toSeq
        number <- valid.compact +: variations(valid.compact)
      yield
        val verdict = VatNumbers.validate(spec.country, number).isRight
        s"${spec.country.value},$number,$verdict"
    Files.writeString(
      Path.of(args.head),
      lines.distinct.mkString("", "\n", "\n")
    )

  /** The number with its first or last digit changed, too short and too long.
    */
  private def variations(number: String): Seq[String] =
    ('0' to '9').map(number.init + _) ++
      ('0' to '9').map(_ +: number.tail) :+
      number.init :+
      (number + "0")
