package io.github.birdofartemis.vat.speccompiler

import java.net.URI
import java.time.LocalDate
import scala.collection.mutable.ListBuffer
import scala.jdk.CollectionConverters.*
import scala.util.Try
import scala.util.control.NonFatal

import org.snakeyaml.engine.v2.api.Load
import org.snakeyaml.engine.v2.api.LoadSettings
import org.snakeyaml.engine.v2.schema.FailsafeSchema

/** Reads and checks a country's YAML file. */
object SpecParser:

  val HolderTypes: Map[String, String] = Map(
    "person"       -> "Person",
    "sole_trader"  -> "SoleTrader",
    "company"      -> "Company",
    "public_body"  -> "PublicBody",
    "legal_entity" -> "LegalEntity",
    "other"        -> "Other",
    "unknown"      -> "Unknown"
  )

  /** @return
    *   the spec, or everything that is wrong with the file
    */
  def parse(fileName: String, yaml: String): Either[List[String], SpecFile] =
    try
      val reader = Reader()
      val spec   = reader.spec(load(yaml), fileName.stripSuffix(".yaml"))
      reader.errors match
        case Nil    => Right(spec)
        case errors => Left(errors.map(error => s"$fileName: $error"))
    catch case NonFatal(error) => Left(List(s"$fileName: ${error.getMessage}"))

  // This schema reads every value as text. Otherwise the start "05" would
  // become the number 5.
  private def load(yaml: String): Any =
    val settings = LoadSettings.builder().setSchema(FailsafeSchema()).build()
    Load(settings).loadFromString(yaml)

  /** Collects errors instead of stopping at the first one. The value returned
    * for something invalid is a placeholder, and is never used.
    */
  private final class Reader:
    private val found = ListBuffer.empty[String]

    def errors: List[String] = found.toList

    def spec(root: Any, expectedCountry: String): SpecFile =
      val fields = map(root, "the file")
      onlyKeys(
        fields,
        "the file",
        Set("country", "name", "prefix", "format", "holders", "sources")
      )
      val country = text(fields, "country", "the file")
      require(
        country == expectedCountry && isCode(country),
        "country must be two upper-case letters and match the file name"
      )
      val prefix =
        if fields.contains("prefix") then text(fields, "prefix", "the file")
        else country
      require(isCode(prefix), "prefix must be two upper-case letters")

      val format  = parts(list(fields, "format", "the file"))
      val holders =
        if fields.contains("holders") then
          list(fields, "holders", "the file").flatMap(holder)
        else Nil
      checkHolders(holders, format)

      SpecFile(
        country,
        text(fields, "name", "the file"),
        prefix,
        format,
        holders,
        list(fields, "sources", "the file").map(source)
      )

    private def parts(items: List[Any]): List[Part] =
      items.foldLeft(List.empty[Part]): (before, item) =>
        before :+ part(item, before.map(_.digits).sum)

    private def part(item: Any, digitsBefore: Int): Part =
      val fields = map(item, "each format item")
      if fields.contains("literal") then
        onlyKeys(fields, "literal", Set("literal"))
        val value = text(fields, "literal", "format")
        require(
          value.forall(c => isUpper(c) || isDigit(c)),
          "literal can only have upper-case letters and digits"
        )
        Part.Literal(value)
      else if fields.contains("digits") then
        onlyKeys(fields, "digits", Set("digits"))
        Part.Digits(count(fields, "digits"))
      else if fields.contains("letters") then
        onlyKeys(fields, "letters", Set("letters"))
        Part.Letters(count(fields, "letters"))
      else if fields.contains("check") then check(fields, digitsBefore)
      else
        found += "each format item must be literal, digits, letters or check"
        Part.Literal("")

    private def check(fields: Map[String, Any], digitsBefore: Int): Part =
      text(fields, "check", "format") match
        case "weighted-mod-11" =>
          onlyKeys(fields, "check", Set("check", "weights", "ten"))
          val weights =
            list(fields, "weights", "check").map(number(_, "each weight"))
          require(
            weights.length == digitsBefore,
            s"check has ${weights.length} weights for $digitsBefore digits"
          )
          val ten = text(fields, "ten", "check")
          require(Set("0", "invalid")(ten), "ten must be 0 or invalid")
          Part.WeightedMod11(weights, tenAsZero = ten == "0")
        case unknown =>
          found += s"unknown check algorithm '$unknown'"
          Part.Digits(1)

    private def holder(item: Any): List[Holder] =
      val fields = map(item, "each holder")
      onlyKeys(fields, "holder", Set("type", "startsWith"))
      val name       = text(fields, "type", "holder")
      val holderType = HolderTypes.getOrElse(
        name, {
          found += s"unknown holder type '$name'"
          ""
        }
      )
      list(fields, "startsWith", "holder").map:
        case start: String => Holder(start, holderType)
        case _             =>
          found += "startsWith must be a list of texts"
          Holder("", holderType)

    private def checkHolders(holders: List[Holder], format: List[Part]): Unit =
      val starts = holders.map(_.startsWith)
      starts
        .diff(starts.distinct)
        .distinct
        .foreach: start =>
          found += s"startsWith '$start' is there more than once"

      val allowed: List[Char => Boolean] = format.flatMap:
        case Part.Literal(text)       => text.toList.map(c => (_: Char) == c)
        case Part.Digits(count)       => List.fill(count)(isDigit)
        case Part.Letters(count)      => List.fill(count)(isUpper)
        case Part.WeightedMod11(_, _) => List((_: Char) => false)
      starts.foreach: start =>
        val fits = start.nonEmpty && start.length <= allowed.length &&
          start.zip(allowed).forall((c, isAllowed) => isAllowed(c))
        require(fits, s"startsWith '$start' doesn't fit the format")

    private def source(item: Any): Source =
      val fields = map(item, "each source")
      onlyKeys(fields, "source", Set("title", "url", "read"))
      val url  = text(fields, "url", "source")
      val read = text(fields, "read", "source")
      require(
        Try(URI(url)).toOption.exists: uri =>
          uri.getScheme == "https" && uri.getHost != null,
        s"source url '$url' must be an https link"
      )
      require(
        Try(LocalDate.parse(read)).isSuccess,
        s"source read '$read' must be a date like 2026-12-31"
      )
      Source(text(fields, "title", "source"), url, read)

    private def require(condition: Boolean, error: => String): Unit =
      if !condition then found += error

    private def map(value: Any, where: String): Map[String, Any] =
      value match
        case fields: java.util.Map[?, ?] =>
          fields.asScala.map((key, item) => key.toString -> item).toMap
        case _ =>
          found += s"$where must have named fields"
          Map.empty

    private def onlyKeys(
        fields: Map[String, Any],
        where: String,
        known: Set[String]
    ): Unit =
      fields.keySet
        .diff(known)
        .foreach: key =>
          found += s"unknown field '$key' in $where"

    private def text(
        fields: Map[String, Any],
        key: String,
        where: String
    ): String =
      fields.get(key) match
        case Some(value: String) if value.trim.nonEmpty => value.trim
        case _                                          =>
          found += s"$where needs a text in '$key'"
          ""

    private def list(
        fields: Map[String, Any],
        key: String,
        where: String
    ): List[Any] =
      fields.get(key) match
        case Some(items: java.util.List[?]) if !items.isEmpty =>
          items.asScala.toList
        case _ =>
          found += s"$where needs a list with at least one item in '$key'"
          Nil

    private def count(fields: Map[String, Any], key: String): Int =
      number(fields(key), key)

    private def number(value: Any, what: String): Int =
      value match
        case text: String if text.toIntOption.exists(n => n > 0 && n < 100) =>
          text.toInt
        case _ =>
          found += s"$what must be a number from 1 to 99"
          1

  private def isDigit(c: Char): Boolean  = c >= '0' && c <= '9'
  private def isUpper(c: Char): Boolean  = c >= 'A' && c <= 'Z'
  private def isCode(s: String): Boolean = s.length == 2 && s.forall(isUpper)
