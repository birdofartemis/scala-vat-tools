package io.github.birdofartemis.vat.server

/** Settings that come from environment variables.
  *
  * @param port
  *   `VAT_PORT`
  * @param maxCount
  *   `VAT_MAX_COUNT`, the most numbers that one request can generate
  */
final case class Config(port: Int, maxCount: Int)

object Config:

  val DefaultPort     = 8080
  val DefaultMaxCount = 1000

  /** @return
    *   the settings, or what is wrong with them
    */
  def from(environment: Map[String, String]): Either[String, Config] =
    def number(name: String, default: Int, max: Int) =
      environment.get(name) match
        case None       => Right(default)
        case Some(text) =>
          text.toIntOption
            .filter(value => value >= 1 && value <= max)
            .toRight(s"$name must be a number between 1 and $max, not '$text'")
    for
      port     <- number("VAT_PORT", DefaultPort, max = 65535)
      maxCount <- number("VAT_MAX_COUNT", DefaultMaxCount, max = 100000)
    yield Config(port, maxCount)
