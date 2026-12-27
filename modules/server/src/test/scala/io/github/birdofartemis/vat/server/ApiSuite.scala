package io.github.birdofartemis.vat.server

import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.net.ServerSocket
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse
import java.net.http.HttpResponse.BodyHandlers
import java.nio.file.Files

import scala.util.Using

import com.github.plokhotnyuk.jsoniter_scala.core.*
import io.github.birdofartemis.vat.core.*
import ox.supervised

import Model.given

/** Starts the real server and calls it over HTTP. */
class ApiSuite extends munit.FunSuite:

  private val MaxCount = 50

  private val client = HttpClient.newHttpClient()

  private type Send =
    (String, HttpRequest.Builder => HttpRequest.Builder) => HttpResponse[String]

  /** Runs a test that can send requests to a new server. */
  private def withServer(name: String)(body: Send => Any): Unit =
    test(name):
      val port = Using.resource(ServerSocket(0))(_.getLocalPort)
      supervised:
        Server(Config(port, MaxCount)).start()
        body: (path, change) =>
          val request =
            HttpRequest.newBuilder(URI(s"http://localhost:$port$path"))
          client.send(change(request).build(), BodyHandlers.ofString())

  private def get(send: Send, path: String) = send(path, _.GET())

  private def post(send: Send, json: String) =
    send(
      "/v1/generate",
      _.header("Content-Type", "application/json")
        .POST(BodyPublishers.ofString(json))
    )

  private def generated(send: Send, json: String): GenerateResponse =
    val response = post(send, json)
    assertEquals(response.statusCode, 200, response.body)
    readFromString[GenerateResponse](response.body)

  private def assertError(
      response: HttpResponse[String],
      status: Int,
      code: ErrorCode
  ): Unit =
    assertEquals(response.statusCode, status, response.body)
    assertEquals(readFromString[ApiError](response.body).code, code)

  withServer("validate explains a valid number"): send =>
    val response = get(send, "/v1/validate/PT299999998")
    assertEquals(response.statusCode, 200)
    assertEquals(
      response.headers.firstValue("Content-Type").get,
      "application/json"
    )
    assertEquals(
      response.body,
      """{"valid":true,"country":"PT","holderType":"person",""" +
        """"confidence":"checksum","compact":"299999998",""" +
        """"formatted":"PT299999998"}"""
    )

  withServer("validate takes the country as a parameter"): send =>
    for path <- List(
        "/v1/validate/299999998?country=pt",
        "/v1/validate/PT%20299.999-998?country=PT",
        "/v1/validate/pt299999998"
      )
    do
      val response = readFromString[ValidateResponse](get(send, path).body)
      assertEquals(response.formatted, Some("PT299999998"), path)

  withServer("an invalid number is a normal answer with a reason"): send =>
    val reasons = List(
      "PT299999999" -> InvalidCode.WrongCheckDigit,
      "PT29999999"  -> InvalidCode.WrongLength,
      "PT29999999A" -> InvalidCode.UnexpectedCharacter,
      "PT099999998" -> InvalidCode.UnexpectedStart
    )
    for (number, code) <- reasons do
      val response = get(send, s"/v1/validate/$number")
      assertEquals(response.statusCode, 200)
      val answer = readFromString[ValidateResponse](response.body)
      assertEquals(answer.valid, false)
      assertEquals(answer.country, "PT")
      assertEquals(answer.reason.map(_.code), Some(code), number)

  withServer("validate needs a supported country"): send =>
    assertError(
      get(send, "/v1/validate/299999998"),
      400,
      ErrorCode.MissingCountry
    )
    for path <- List("/v1/validate/ZZ123", "/v1/validate/123?country=ZZ") do
      assertError(get(send, path), 400, ErrorCode.UnsupportedCountry)

  withServer("generate gives one number by default"): send =>
    val answer = generated(send, """{"country":"PT"}""")
    assertEquals(answer.numbers.size, 1)
    assert(VatNumbers.validate(answer.numbers.head.formatted).isRight)

  withServer("generated numbers are different, and of the type asked"): send =>
    val answer = generated(
      send,
      s"""{"country":"PT","holderType":"legal_entity","count":$MaxCount}"""
    )
    assertEquals(answer.numbers.distinct.size, MaxCount)
    for number <- answer.numbers do
      assertEquals(
        VatNumbers.validate(number.formatted).map(_.holderType),
        Right(HolderType.LegalEntity)
      )

  withServer("the same seed gives the same numbers"): send =>
    val request = """{"country":"PT","count":5,"seed":42}"""
    val answer  = generated(send, request)
    assertEquals(generated(send, request), answer)
    assertEquals(
      Right(answer.numbers.head.compact),
      VatNumbers.generate(CountryCode("PT"), 42).map(_.compact)
    )

  withServer("the seed in an answer gives the same numbers again"): send =>
    val answer = generated(send, """{"country":"PT","count":3}""")
    assertEquals(
      generated(
        send,
        s"""{"country":"PT","count":3,"seed":${answer.seed}}"""
      ),
      answer
    )

  withServer("generate explains wrong requests"): send =>
    val errors = List(
      """{"country":"ZZ"}""" -> ErrorCode.UnsupportedCountry,
      """{"country":"PT","holderType":"company"}""" ->
        ErrorCode.UnsupportedHolderType,
      """{"country":"PT","holderType":"king"}""" -> ErrorCode.InvalidRequest,
      """{"country":"PT","holder":"person"}"""   -> ErrorCode.InvalidRequest,
      """{"country":"PT","count":0}"""           -> ErrorCode.InvalidRequest,
      s"""{"country":"PT","count":${MaxCount + 1}}""" ->
        ErrorCode.InvalidRequest,
      """{"country":"PT","seed":-1}""" -> ErrorCode.InvalidRequest,
      """{}"""                         -> ErrorCode.InvalidRequest,
      """not json"""                   -> ErrorCode.InvalidRequest
    )
    for (json, code) <- errors do assertError(post(send, json), 400, code)

  withServer("error messages are short enough to read"): send =>
    val body    = post(send, """{"country":"PT","holderType":"king"}""").body
    val message = readFromString[ApiError](body).message
    assert(message.contains("expected one of"), message)
    assert(!message.contains("\n"), message)

  withServer("a very large request is refused"): send =>
    val json = s"""{"country":"${"P" * 20000}"}"""
    assertError(post(send, json), 413, ErrorCode.InvalidRequest)

  withServer("countries lists what is supported"): send =>
    val response = get(send, "/v1/countries")
    assertEquals(response.statusCode, 200)
    val countries = readFromString[CountriesResponse](response.body).countries
    assertEquals(
      countries.map(_.country),
      VatNumbers.countries.map(_.country.value)
    )
    val portugal = countries.find(_.country == "PT").get
    assertEquals(portugal.confidence, Confidence.Checksum)
    assert(portugal.holderTypes.contains(HolderType.LegalEntity))
    assert(portugal.sources.nonEmpty)

  withServer("health answers"): send =>
    val response = get(send, "/health")
    assertEquals(response.statusCode, 200)
    assertEquals(response.body, """{"status":"ok"}""")

  withServer("unknown paths and methods are JSON errors"): send =>
    assertError(get(send, "/v1/nothing"), 404, ErrorCode.NotFound)
    assertError(get(send, "/v1/generate"), 405, ErrorCode.MethodNotAllowed)

  withServer("openapi.yaml is served, and the file is up to date"): send =>
    val response = get(send, "/openapi.yaml")
    assertEquals(response.statusCode, 200)
    assert(
      response.headers
        .firstValue("Content-Type")
        .get
        .startsWith("application/yaml")
    )
    assertEquals(
      Files.readString(OpenApiFile.path),
      response.body,
      "Update the file as explained in OpenApiFile.scala"
    )

  withServer("VAT numbers are not logged"): send =>
    val captured = ByteArrayOutputStream()
    val original = System.err
    System.setErr(PrintStream(captured))
    try
      get(send, "/v1/validate/PT299999998")
      get(send, "/v1/validate/299999998")
      get(send, "/v1/nothing/299999998")
      post(send, """{"country":"299999998"}""")
    finally System.setErr(original)
    assert(!captured.toString.contains("299999998"), captured.toString)
