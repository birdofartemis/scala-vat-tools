package io.github.birdofartemis.vat.server

import org.slf4j.LoggerFactory
import sttp.model.StatusCode
import sttp.shared.Identity
import sttp.tapir.*
import sttp.tapir.json.jsoniter.*
import sttp.tapir.server.interceptor.decodefailure.DefaultDecodeFailureHandler
import sttp.tapir.server.interceptor.exception.DefaultExceptionHandler
import sttp.tapir.server.interceptor.log.DefaultServerLog
import sttp.tapir.server.interceptor.reject.DefaultRejectHandler
import sttp.tapir.server.model.EndpointExtensions.*
import sttp.tapir.server.model.ValuedEndpointOutput
import sttp.tapir.server.netty.sync.NettySyncServer
import sttp.tapir.server.netty.sync.NettySyncServerOptions

import Model.given

/** The HTTP server, ready to start. */
object Server:

  private val MaxBodyBytes = 10_000L

  private val log = LoggerFactory.getLogger("vat-server")

  def apply(config: Config): NettySyncServer =
    NettySyncServer(options)
      .host("0.0.0.0")
      .port(config.port)
      .addEndpoints(
        Api(config.maxCount).endpoints
          .map(_.maxRequestBodyLength(MaxBodyBytes))
      )

  private def options: NettySyncServerOptions =
    NettySyncServerOptions.customiseInterceptors
      .decodeFailureHandler(
        DefaultDecodeFailureHandler[Identity].copy(
          response = (status, _, message) => errorOutput(status, message)
        )
      )
      .rejectHandler(
        DefaultRejectHandler(
          errorOutput,
          Some(DefaultRejectHandler.Responses.NotFound)
        )
      )
      .exceptionHandler(DefaultExceptionHandler(errorOutput))
      .serverLog(serverLog)
      .options

  /** Errors that Tapir finds look like the ones that [[Api]] finds. */
  private def errorOutput(
      status: StatusCode,
      message: String
  ): ValuedEndpointOutput[?] =
    val code = status match
      case StatusCode.NotFound            => ErrorCode.NotFound
      case StatusCode.MethodNotAllowed    => ErrorCode.MethodNotAllowed
      case StatusCode.InternalServerError => ErrorCode.InternalError
      case _                              => ErrorCode.InvalidRequest
    ValuedEndpointOutput(
      statusCode.and(jsonBody[ApiError]),
      (status, ApiError(code, message))
    )

  /** Only unexpected errors are logged. A person's VAT number is personal data,
    * and it is part of the address, so the address must stay out of the log.
    */
  private val serverLog: DefaultServerLog[Identity] =
    DefaultServerLog[Identity](
      doLogWhenReceived = _ => (),
      doLogWhenHandled = (_, _) => (),
      doLogAllDecodeFailures = (_, _) => (),
      doLogExceptions = (message, error) => log.error(message, error),
      noLog = (),
      logWhenHandled = false,
      showRequest = _.method.method
    )
