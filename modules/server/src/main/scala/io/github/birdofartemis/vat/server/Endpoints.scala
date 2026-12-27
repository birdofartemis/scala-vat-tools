package io.github.birdofartemis.vat.server

import java.nio.charset.StandardCharsets.UTF_8

import sttp.apispec.openapi.Info
import sttp.apispec.openapi.circe.yaml.*
import sttp.model.MediaType
import sttp.model.StatusCode
import sttp.tapir.*
import sttp.tapir.docs.openapi.OpenAPIDocsInterpreter
import sttp.tapir.json.jsoniter.*

import Model.given

/** What the API looks like, without what it does. */
object Endpoints:

  private val v1 = endpoint
    .in("v1")
    .errorOut(statusCode(StatusCode.BadRequest).and(jsonBody[ApiError]))

  val validate: PublicEndpoint[
    (String, Option[String]),
    ApiError,
    ValidateResponse,
    Any
  ] = v1.get
    .in("validate" / path[String]("number").example("PT299999998"))
    .in(
      query[Option[String]]("country")
        .description(
          "ISO 3166 code. Needed when the number has no country prefix"
        )
    )
    .out(jsonBody[ValidateResponse])
    .name("validate")
    .summary("Validate a VAT number")
    .description(
      "Spaces, dots, dashes and lower case are accepted. An invalid number " +
        "is a normal answer, with the reason. A valid number follows the " +
        "country's rules, but may not have been issued to anyone."
    )

  val generate
      : PublicEndpoint[GenerateRequest, ApiError, GenerateResponse, Any] =
    v1.post
      .in("generate")
      .in(jsonBody[GenerateRequest])
      .out(jsonBody[GenerateResponse])
      .name("generate")
      .summary("Generate valid VAT numbers for tests")
      .description(
        "The numbers are all different. They are random, so one could match the number of a real " +
          "person or company."
      )

  val countries: PublicEndpoint[Unit, Unit, CountriesResponse, Any] =
    endpoint.get
      .in("v1" / "countries")
      .out(jsonBody[CountriesResponse])
      .name("countries")
      .summary("List the supported countries and their official sources")

  val health: PublicEndpoint[Unit, Unit, Health, Any] =
    endpoint.get
      .in("health")
      .out(jsonBody[Health])
      .name("health")
      .summary("Check that the service is running")

  val openApi: PublicEndpoint[Unit, Unit, String, Any] =
    endpoint.get
      .in("openapi.yaml")
      .out(stringBodyAnyFormat(Codec.string.format(Yaml), UTF_8))

  private object Yaml extends CodecFormat:
    def mediaType: MediaType = MediaType("application", "yaml")

  /** The OpenAPI description, which is also in the repository's `openapi.yaml`.
    */
  lazy val openApiYaml: String =
    OpenAPIDocsInterpreter()
      .toOpenAPI(
        List(validate, generate, countries, health),
        Info(
          title = "scala-vat-tools",
          version = "1",
          description = Some("Validates and generates VAT numbers.")
        )
      )
      .toYaml
