package io.github.birdofartemis.vat.speccompiler

import java.nio.file.Files
import java.nio.file.Path
import scala.jdk.CollectionConverters.*
import scala.util.Using

/** Turns the country YAML files into Scala code for `core`. */
object SpecCompiler:

  /** Compiles every `.yaml` file in a folder.
    *
    * @param objectName
    *   the name of the generated object, whose `all` lists the specs
    * @return
    *   the Scala code, or everything that is wrong with the files
    */
  def compile(
      folder: Path,
      objectName: String
  ): Either[List[String], String] =
    val files = Using.resource(Files.list(folder)): stream =>
      stream.iterator.asScala
        .filter(_.getFileName.toString.endsWith(".yaml"))
        .toList
        .sortBy(_.getFileName.toString)
    val results = files.map: file =>
      SpecParser.parse(file.getFileName.toString, Files.readString(file))

    val specs  = results.collect { case Right(spec) => spec }
    val errors = results.collect { case Left(errors) => errors }.flatten ++
      repeatedPrefixes(specs)
    Either.cond(errors.isEmpty, render(specs, objectName), errors)

  private def repeatedPrefixes(specs: List[SpecFile]): List[String] =
    specs
      .groupBy(_.prefix)
      .collect:
        case (prefix, repeated) if repeated.length > 1 =>
          val countries = repeated.map(_.country).mkString(" and ")
          s"$countries have the same prefix, $prefix"
      .toList

  private def render(specs: List[SpecFile], objectName: String): String =
    s"""// Generated from the country YAML files. Don't edit.
       |package io.github.birdofartemis.vat.core
       |
       |private[core] object $objectName:
       |  val all: List[Spec] = ${list(specs.map(_.country))}
       |${specs.map(render).mkString}""".stripMargin

  private def render(spec: SpecFile): String =
    s"""
       |  private lazy val ${spec.country}: Spec = Spec(
       |    country = CountryCode(${quote(spec.country)}),
       |    name = ${quote(spec.name)},
       |    prefix = ${quote(spec.prefix)},
       |    segments = ${list(spec.format.map(render))},
       |    holderRules = ${list(spec.holders.map(render))},
       |    sources = ${list(spec.sources.map(render))}
       |  )
       |""".stripMargin

  private def render(part: Part): String = part match
    case Part.Literal(text)  => s"Segment.Literal(${quote(text)})"
    case Part.Digits(count)  => s"Segment.Digits($count)"
    case Part.Letters(count) => s"Segment.Letters($count)"
    case Part.WeightedMod11(weights, tenAsZero) =>
      val values = list(weights.map(_.toString))
      s"Segment.Check(CheckAlgorithm.WeightedMod11($values, $tenAsZero))"

  private def render(holder: Holder): String =
    s"HolderRule(${quote(holder.startsWith)}, HolderType.${holder.holderType})"

  private def render(source: Source): String =
    val values = List(source.title, source.url, source.read)
    s"Source(${values.map(quote).mkString(", ")})"

  private def list(items: List[String]): String =
    items.mkString("List(", ", ", ")")

  /** A Scala string literal, with anything unusual written as `\\uXXXX`. */
  private def quote(text: String): String =
    val escaped = text.map:
      case c @ ('"' | '\\')          => s"\\$c"
      case c if c >= ' ' && c <= '~' => c.toString
      case c                         => f"\\u${c.toInt}%04x"
    escaped.mkString("\"", "", "\"")
